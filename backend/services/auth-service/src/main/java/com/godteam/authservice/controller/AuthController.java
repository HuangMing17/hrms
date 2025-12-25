package com.godteam.authservice.controller;

import com.godteam.authservice.dto.*;
import com.godteam.authservice.dto.response.ApiResponse;
import com.godteam.authservice.dto.ResetPasswordRequest;
import com.godteam.authservice.service.AuthService;
import com.godteam.authservice.service.RateLimitService;
import com.godteam.authservice.util.RequestIdGenerator;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * REST Controller cho authentication endpoints
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Slf4j
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final RateLimitService rateLimitService;

    /**
     * Đăng nhập
     * POST /auth/login
     */
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<?>> login(@Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest) {
        String requestId = RequestIdGenerator.generate();
        String usernameOrEmail = request.getUsernameOrEmail();
        log.info("[RequestId: {}] Login attempt for user: {}", requestId, usernameOrEmail);

        // Rate limiting check
        String rateLimitKey = "login:" + usernameOrEmail.toLowerCase();
        if (!rateLimitService.isAllowed(rateLimitKey)) {
            int remainingAttempts = rateLimitService.getRemainingAttempts(rateLimitKey);
            long timeToReset = rateLimitService.getTimeToReset(rateLimitKey);

            log.warn("[RequestId: {}] Rate limit exceeded for user: {}", requestId, usernameOrEmail);

            Map<String, Object> errorData = new HashMap<>();
            errorData.put("message", "Too many login attempts. Please try again later.");
            errorData.put("remainingAttempts", remainingAttempts);
            errorData.put("timeToResetSeconds", timeToReset);

            ApiResponse<Map<String, Object>> response = ApiResponse.error(
                    "Too many login attempts. Please try again in " + (timeToReset / 60) + " minutes.",
                    HttpStatus.TOO_MANY_REQUESTS.value());
            response.setRequestId(requestId);
            response.setPath(httpRequest.getRequestURI());
            response.setData(errorData);

            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(response);
        }

        try {
            AuthResponse data = authService.login(request);

            // Reset rate limit on successful login
            rateLimitService.resetLimit(rateLimitKey);

            ApiResponse<AuthResponse> response = ApiResponse.success(data, "Login successful");
            response.setRequestId(requestId);
            response.setPath(httpRequest.getRequestURI());
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            // Rate limit will be incremented by isAllowed() call above
            // Don't reset on failed login
            log.error("[RequestId: {}] Login failed for user: {}", requestId, usernameOrEmail, e);
            throw e;
        }
    }

    /**
     * Đăng ký user mới
     * POST /auth/register
     */
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthResponse>> register(@Valid @RequestBody RegisterRequest request,
            HttpServletRequest httpRequest) {
        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Registration attempt for username: {}", requestId, request.getUsername());
        AuthResponse data = authService.register(request);
        ApiResponse<AuthResponse> response = ApiResponse.success(data, "Registration successful",
                HttpStatus.CREATED.value());
        response.setRequestId(requestId);
        response.setPath(httpRequest.getRequestURI());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Đăng nhập bằng Google/Firebase
     * POST /auth/firebase-login
     */
    @PostMapping("/firebase-login")
    public ResponseEntity<ApiResponse<AuthResponse>> firebaseLogin(@Valid @RequestBody FirebaseLoginRequest request,
            HttpServletRequest httpRequest) {
        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Firebase login attempt", requestId);
        AuthResponse data = authService.loginWithFirebase(request.getIdToken());
        ApiResponse<AuthResponse> response = ApiResponse.success(data, "Firebase login successful");
        response.setRequestId(requestId);
        response.setPath(httpRequest.getRequestURI());
        return ResponseEntity.ok(response);
    }

    /**
     * Refresh token
     * POST /auth/refresh
     */
    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthResponse>> refreshToken(@RequestHeader("Authorization") String authHeader,
            HttpServletRequest httpRequest) {
        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Token refresh attempt", requestId);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new RuntimeException("Invalid authorization header");
        }
        String refreshToken = authHeader.substring(7);
        AuthResponse data = authService.refreshToken(refreshToken);
        ApiResponse<AuthResponse> response = ApiResponse.success(data, "Token refreshed successfully");
        response.setRequestId(requestId);
        response.setPath(httpRequest.getRequestURI());
        return ResponseEntity.ok(response);
    }

    /**
     * Forgot password - Generate reset link
     * POST /auth/forgot-password
     */
    @PostMapping("/forgot-password")
    public ResponseEntity<ApiResponse<Map<String, String>>> forgotPassword(
            @Valid @RequestBody ForgotPasswordRequest request,
            HttpServletRequest httpRequest) {
        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Forgot password request for: {}", requestId, request.getEmail());
        String resetLink = authService.forgotPassword(request.getEmail());
        Map<String, String> payload = new HashMap<>();
        payload.put("resetLink", resetLink);
        payload.put("info", "Please send this link to user via email");
        ApiResponse<Map<String, String>> response = ApiResponse.success(payload,
                "Password reset link generated successfully");
        response.setRequestId(requestId);
        response.setPath(httpRequest.getRequestURI());
        return ResponseEntity.ok(response);
    }

    /**
     * Logout (optional - client should just discard token)
     * POST /auth/logout
     */
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Object>> logout(HttpServletRequest httpRequest) {
        String requestId = RequestIdGenerator.generate();
        ApiResponse<Object> response = ApiResponse.success(null, "Logged out successfully");
        response.setRequestId(requestId);
        response.setPath(httpRequest.getRequestURI());
        return ResponseEntity.ok(response);
    }

    /**
     * Validate reset token
     * GET /auth/validate-reset-token?token={token}
     */
    @GetMapping("/validate-reset-token")
    public ResponseEntity<ApiResponse<Map<String, Object>>> validateResetToken(
            @RequestParam("token") String token,
            HttpServletRequest httpRequest) {
        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Validate reset token request", requestId);
        boolean isValid = authService.validateResetToken(token);
        Map<String, Object> payload = new HashMap<>();
        payload.put("valid", isValid);
        payload.put("message", isValid ? "Token is valid" : "Token is invalid or expired");
        ApiResponse<Map<String, Object>> response = ApiResponse.success(payload,
                isValid ? "Token is valid" : "Token is invalid or expired");
        response.setRequestId(requestId);
        response.setPath(httpRequest.getRequestURI());
        return ResponseEntity.ok(response);
    }

    /**
     * Reset password với token
     * POST /auth/reset-password
     */
    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponse<Object>> resetPassword(
            @Valid @RequestBody ResetPasswordRequest request,
            HttpServletRequest httpRequest) {
        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Reset password request with token", requestId);
        authService.resetPassword(request.getToken(), request.getNewPassword());
        ApiResponse<Object> response = ApiResponse.success(null, "Password reset successfully");
        response.setRequestId(requestId);
        response.setPath(httpRequest.getRequestURI());
        return ResponseEntity.ok(response);
    }

    /**
     * Health check endpoint
     * GET /auth/health
     */
    @GetMapping("/health")
    public ResponseEntity<ApiResponse<Map<String, String>>> health(HttpServletRequest httpRequest) {
        String requestId = RequestIdGenerator.generate();
        Map<String, String> payload = new HashMap<>();
        payload.put("status", "UP");
        payload.put("service", "auth-service");
        ApiResponse<Map<String, String>> response = ApiResponse.success(payload, "Auth service is up");
        response.setRequestId(requestId);
        response.setPath(httpRequest.getRequestURI());
        return ResponseEntity.ok(response);
    }
}
