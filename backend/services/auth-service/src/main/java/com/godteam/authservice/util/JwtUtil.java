package com.godteam.authservice.util;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * Utility class cho JWT token management
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Component
public class JwtUtil {

    @Value("${jwt.secret}")
    private String jwtSecret;

    @Value("${jwt.expiration}")
    private long jwtExpiration; // milliseconds

    @Value("${jwt.refresh-expiration}")
    private long jwtRefreshExpiration; // milliseconds

    /**
     * Generate access token từ Authentication
     */
    public String generateAccessToken(Authentication authentication) {
        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        return generateAccessToken(userDetails);
    }

    /**
     * Generate access token từ UserDetails
     * Tách roles và permissions thành 2 claims riêng để dễ quản lý
     */
    public String generateAccessToken(UserDetails userDetails) {
        Map<String, Object> claims = new HashMap<>();

        // Tách roles và permissions
        java.util.List<String> roles = new java.util.ArrayList<>();
        java.util.List<String> permissions = new java.util.ArrayList<>();

        userDetails.getAuthorities().forEach(authority -> {
            String authorityName = authority.getAuthority();
            if (authorityName.startsWith("ROLE_")) {
                // Role: bỏ prefix "ROLE_"
                roles.add(authorityName.substring(5));
            } else {
                // Permission
                permissions.add(authorityName);
            }
        });

        claims.put("roles", roles);
        claims.put("permissions", permissions);

        // Giữ lại "authorities" để backward compatibility (optional)
        // claims.put("authorities", userDetails.getAuthorities().stream()
        // .map(GrantedAuthority::getAuthority)
        // .collect(Collectors.toList()));

        return createToken(claims, userDetails.getUsername(), jwtExpiration);
    }

    /**
     * Generate refresh token
     */
    public String generateRefreshToken(String username) {
        return createToken(new HashMap<>(), username, jwtRefreshExpiration);
    }

    /**
     * Tạo token với claims, subject và expiration time
     */
    private String createToken(Map<String, Object> claims, String subject, long expiration) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + expiration);

        return Jwts.builder()
                .setClaims(claims)
                .setSubject(subject)
                .setIssuedAt(now)
                .setExpiration(expiryDate)
                .signWith(getSigningKey(), SignatureAlgorithm.HS512)
                .compact();
    }

    /**
     * Lấy username từ token
     */
    public String getUsernameFromToken(String token) {
        return getClaims(token).getSubject();
    }

    /**
     * Lấy expiration date từ token
     */
    public Date getExpirationDateFromToken(String token) {
        return getClaims(token).getExpiration();
    }

    /**
     * Lấy all claims từ token
     */
    private Claims getClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSigningKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    /**
     * Validate token
     */
    public boolean validateToken(String token) {
        try {
            Jwts.parserBuilder()
                    .setSigningKey(getSigningKey())
                    .build()
                    .parseClaimsJws(token);
            return true;
        } catch (MalformedJwtException ex) {
            throw new RuntimeException("Invalid JWT token");
        } catch (ExpiredJwtException ex) {
            throw new RuntimeException("Expired JWT token");
        } catch (UnsupportedJwtException ex) {
            throw new RuntimeException("Unsupported JWT token");
        } catch (IllegalArgumentException ex) {
            throw new RuntimeException("JWT claims string is empty");
        }
    }

    /**
     * Kiểm tra token đã hết hạn chưa
     */
    public boolean isTokenExpired(String token) {
        Date expiration = getExpirationDateFromToken(token);
        return expiration.before(new Date());
    }

    /**
     * Lấy signing key
     */
    private SecretKey getSigningKey() {
        byte[] keyBytes = jwtSecret.getBytes(StandardCharsets.UTF_8);
        return Keys.hmacShaKeyFor(keyBytes);
    }

    /**
     * Lấy thời gian còn lại của token (seconds)
     */
    public long getTokenExpirationInSeconds(String token) {
        Date expiration = getExpirationDateFromToken(token);
        return (expiration.getTime() - new Date().getTime()) / 1000;
    }

    /**
     * Lấy roles từ token claims
     */
    @SuppressWarnings("unchecked")
    public java.util.List<String> getRolesFromToken(String token) {
        Claims claims = getClaims(token);
        Object rolesObj = claims.get("roles");
        if (rolesObj instanceof java.util.List) {
            return (java.util.List<String>) rolesObj;
        }
        return new java.util.ArrayList<>();
    }

    /**
     * Lấy permissions từ token claims
     */
    @SuppressWarnings("unchecked")
    public java.util.List<String> getPermissionsFromToken(String token) {
        Claims claims = getClaims(token);
        Object permissionsObj = claims.get("permissions");
        if (permissionsObj instanceof java.util.List) {
            return (java.util.List<String>) permissionsObj;
        }
        return new java.util.ArrayList<>();
    }
}
