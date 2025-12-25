package com.godteam.authservice.service;

import com.godteam.authservice.dto.AuthResponse;
import com.godteam.authservice.dto.LoginRequest;
import com.godteam.authservice.dto.RegisterRequest;
import com.godteam.authservice.dto.request.CreateUserInternalRequest;
import com.godteam.authservice.dto.response.CreateUserInternalResponse;
import com.godteam.authservice.entity.Role;
import com.godteam.authservice.entity.User;
import com.godteam.authservice.repository.RoleRepository;
import com.godteam.authservice.repository.UserRepository;
import com.godteam.authservice.util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Service xử lý authentication và authorization
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final FirebaseService firebaseService;

    @org.springframework.beans.factory.annotation.Value("${app.frontend-url:http://localhost:3000}")
    private String frontendUrl;

    /**
     * Đăng nhập
     */
    @Transactional
    public AuthResponse login(LoginRequest request) {
        try {
            // Authenticate user
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.getUsernameOrEmail(),
                            request.getPassword()));

            SecurityContextHolder.getContext().setAuthentication(authentication);

            // Generate JWT token
            String accessToken = jwtUtil.generateAccessToken(authentication);
            String refreshToken = jwtUtil.generateRefreshToken(authentication.getName());

            // Update last login - load user với roles và permissions trước
            User user = getUserByUsernameOrEmail(request.getUsernameOrEmail());

            user.setLastLogin(LocalDateTime.now());
            user.setFailedLoginAttempts(0);
            userRepository.save(user);

            // Evict cache after update
            evictUserCache(user.getEmail(), user.getUsername());

            // Build response - user đã có roles và permissions được load
            return buildAuthResponse(user, accessToken, refreshToken);

        } catch (Exception e) {
            // Handle failed login
            handleFailedLogin(request.getUsernameOrEmail());
            throw new RuntimeException("Invalid username/email or password", e);
        }
    }

    /**
     * Đăng ký user mới
     */
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        // Check username exists
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new RuntimeException("Username is already taken");
        }

        // Check email exists (not cached - always check fresh)
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email is already registered");
        }

        // Create new user
        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .phoneNumber(request.getPhoneNumber())
                .isActive(true)
                .isLocked(false)
                .failedLoginAttempts(0)
                .passwordChangedAt(LocalDateTime.now())
                .build();

        // Assign default role (EMPLOYEE)
        Role employeeRole = roleRepository.findByName("EMPLOYEE")
                .orElseThrow(() -> new RuntimeException("Default role not found"));
        user.addRole(employeeRole);

        // Save user
        user = userRepository.save(user);

        // Evict cache for new user
        evictUserCache(user.getEmail(), user.getUsername());

        // Generate tokens
        UserDetails userDetails = org.springframework.security.core.userdetails.User
                .withUsername(user.getUsername())
                .password(user.getPassword())
                .authorities("ROLE_EMPLOYEE")
                .build();

        String accessToken = jwtUtil.generateAccessToken(userDetails);
        String refreshToken = jwtUtil.generateRefreshToken(user.getUsername());

        log.info("User registered successfully: {}", user.getUsername());

        return buildAuthResponse(user, accessToken, refreshToken);
    }

    /**
     * Refresh token
     */
    @Transactional(readOnly = true)
    public AuthResponse refreshToken(String refreshToken) {
        // Validate refresh token
        if (!jwtUtil.validateToken(refreshToken)) {
            throw new RuntimeException("Invalid refresh token");
        }

        // Get username from token
        String username = jwtUtil.getUsernameFromToken(refreshToken);

        // Load user with roles and permissions (cached)
        User user = getUserByUsername(username);

        // Generate new tokens
        UserDetails userDetails = org.springframework.security.core.userdetails.User
                .withUsername(user.getUsername())
                .password(user.getPassword())
                .authorities(user.getRoles().stream()
                        .map(role -> "ROLE_" + role.getName())
                        .toArray(String[]::new))
                .build();

        String newAccessToken = jwtUtil.generateAccessToken(userDetails);
        String newRefreshToken = jwtUtil.generateRefreshToken(user.getUsername());

        return buildAuthResponse(user, newAccessToken, newRefreshToken);
    }

    /**
     * Build AuthResponse từ user và tokens
     * User đã được load với roles và permissions bằng fetch join
     */
    private AuthResponse buildAuthResponse(User user, String accessToken, String refreshToken) {
        // Debug: Log user state
        log.info("Building auth response for user: {}, user.getId(): {}", user.getUsername(), user.getId());

        // Reload user với roles và permissions để đảm bảo data được load
        // (Vì có thể user object đã detached hoặc lazy loading chưa được trigger)
        User userWithRoles = userRepository.findByIdWithRolesAndPermissions(user.getId())
                .orElseGet(() -> {
                    log.warn("Failed to load user with roles, falling back to regular findById");
                    return userRepository.findById(user.getId())
                            .orElseThrow(() -> new RuntimeException("User not found"));
                });

        // User đã được load với roles (EAGER) và permissions (fetch join)
        Set<Role> roles = userWithRoles.getRoles();

        log.info("User {} has {} roles loaded", userWithRoles.getUsername(),
                roles != null ? roles.size() : 0);

        if (roles == null || roles.isEmpty()) {
            log.warn("User {} has no roles assigned. User ID: {}", userWithRoles.getUsername(), userWithRoles.getId());
        } else {
            // Log role names
            Set<String> roleNamesDebug = roles.stream()
                    .map(Role::getName)
                    .collect(Collectors.toSet());
            log.info("User {} roles: {}", userWithRoles.getUsername(), roleNamesDebug);
        }

        // Collect role names
        Set<String> roleNames = roles != null ? roles.stream()
                .map(Role::getName)
                .collect(Collectors.toSet()) : new HashSet<>();

        // Collect permissions - permissions đã được fetch join nên sẽ có sẵn
        Set<String> permissionNames = new HashSet<>();
        if (roles != null) {
            for (Role role : roles) {
                // Permissions đã được load bằng fetch join trong
                // findByIdWithRolesAndPermissions
                Set<com.godteam.authservice.entity.Permission> permissions = role.getPermissions();
                log.debug("Role {} has {} permissions", role.getName(),
                        permissions != null ? permissions.size() : 0);

                if (permissions != null && !permissions.isEmpty()) {
                    permissionNames.addAll(permissions.stream()
                            .map(com.godteam.authservice.entity.Permission::getName)
                            .collect(Collectors.toSet()));
                } else {
                    log.warn("Role {} has no permissions loaded", role.getName());
                }
            }
        }

        log.info("Building auth response for user: {}, roles: {} ({}), permissions: {} ({})",
                userWithRoles.getUsername(), roleNames, roleNames.size(),
                permissionNames.size(), permissionNames.size());

        AuthResponse.UserInfo userInfo = AuthResponse.UserInfo.builder()
                .id(userWithRoles.getId())
                .username(userWithRoles.getUsername())
                .email(userWithRoles.getEmail())
                .fullName(userWithRoles.getFullName())
                .roles(roleNames)
                .permissions(permissionNames)
                .build();

        return AuthResponse.builder()
                .accessToken(accessToken)
                .tokenType("Bearer")
                .expiresIn(jwtUtil.getTokenExpirationInSeconds(accessToken))
                .refreshToken(refreshToken)
                .user(userInfo)
                .build();
    }

    /**
     * Đăng nhập/Đăng ký bằng Firebase (Google Sign-In)
     */
    @Transactional
    public AuthResponse loginWithFirebase(String firebaseIdToken) {
        try {
            // Verify Firebase token
            var firebaseToken = firebaseService.verifyIdToken(firebaseIdToken);
            var firebaseUserInfo = firebaseService.getUserInfoFromToken(firebaseToken);

            // Check if user exists by Firebase UID
            User user = userRepository.findByFirebaseUid(firebaseUserInfo.getUid())
                    .orElseGet(() -> {
                        // Check if user exists by email
                        return userRepository.findByEmail(firebaseUserInfo.getEmail())
                                .map(existingUser -> {
                                    // Link Firebase UID to existing user
                                    existingUser.setFirebaseUid(firebaseUserInfo.getUid());
                                    existingUser.setOauthProvider("GOOGLE");
                                    existingUser.setProfilePictureUrl(firebaseUserInfo.getPicture());
                                    log.info("Linked Firebase UID to existing user: {}", existingUser.getEmail());
                                    return userRepository.save(existingUser);
                                })
                                .orElseGet(() -> {
                                    // Create new user
                                    User newUser = createUserFromFirebase(firebaseUserInfo);
                                    log.info("Created new user from Firebase: {}", newUser.getEmail());
                                    return newUser;
                                });
                    });

            // Reload user with roles and permissions before building response
            User userWithRoles = userRepository.findByIdWithRolesAndPermissions(user.getId())
                    .orElse(user);

            // Update last login
            userWithRoles.setLastLogin(LocalDateTime.now());
            userRepository.save(userWithRoles);

            user = userWithRoles;

            // Generate JWT tokens
            UserDetails userDetails = org.springframework.security.core.userdetails.User
                    .withUsername(user.getUsername())
                    .password(user.getPassword() != null ? user.getPassword() : "")
                    .authorities(user.getRoles().stream()
                            .map(role -> "ROLE_" + role.getName())
                            .toArray(String[]::new))
                    .build();

            String accessToken = jwtUtil.generateAccessToken(userDetails);
            String refreshToken = jwtUtil.generateRefreshToken(user.getUsername());

            log.info("User logged in with Firebase: {}", user.getEmail());

            return buildAuthResponse(user, accessToken, refreshToken);

        } catch (Exception e) {
            log.error("Firebase login failed", e);
            throw new RuntimeException("Firebase authentication failed: " + e.getMessage(), e);
        }
    }

    /**
     * Tạo user mới từ Firebase info
     */
    private User createUserFromFirebase(FirebaseService.FirebaseUserInfo firebaseUserInfo) {
        // Generate username from email
        String username = firebaseUserInfo.getEmail().split("@")[0];
        int suffix = 1;
        String originalUsername = username;
        while (userRepository.existsByUsername(username)) {
            username = originalUsername + suffix++;
        }

        // Split name into first and last name
        String[] nameParts = firebaseUserInfo.getName() != null
                ? firebaseUserInfo.getName().split(" ", 2)
                : new String[] { "", "" };
        String firstName = nameParts.length > 0 ? nameParts[0] : "";
        String lastName = nameParts.length > 1 ? nameParts[1] : "";

        // Create user
        User user = User.builder()
                .username(username)
                .email(firebaseUserInfo.getEmail())
                .password(passwordEncoder.encode(java.util.UUID.randomUUID().toString())) // Random password
                .firstName(firstName)
                .lastName(lastName)
                .firebaseUid(firebaseUserInfo.getUid())
                .oauthProvider("GOOGLE")
                .profilePictureUrl(firebaseUserInfo.getPicture())
                .isActive(true)
                .isLocked(false)
                .failedLoginAttempts(0)
                .build();

        // Assign default role
        Role employeeRole = roleRepository.findByName("EMPLOYEE")
                .orElseThrow(() -> new RuntimeException("Default role not found"));
        user.addRole(employeeRole);

        return userRepository.save(user);
    }

    /**
     * Request forgot password
     * Generate password reset token và link
     */
    @Transactional
    public String forgotPassword(String email) {
        // Check if user exists in our database (cached)
        User user = getUserByEmail(email);

        // Validate user is active
        if (!user.getIsActive()) {
            throw new RuntimeException("User account is not active");
        }

        // Generate password reset token
        String resetToken = java.util.UUID.randomUUID().toString();
        user.setPasswordResetToken(resetToken);
        user.setPasswordResetTokenExpiry(LocalDateTime.now().plusDays(7)); // 7 days expiry
        userRepository.save(user);

        // Generate reset link
        String resetLink = generatePasswordResetLink(resetToken);

        log.info("Password reset link generated for: {}", email);
        return resetLink;
    }

    /**
     * Reset password với token
     */
    @Transactional
    public void resetPassword(String token, String newPassword) {
        User user = userRepository.findAll().stream()
                .filter(u -> token.equals(u.getPasswordResetToken()))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Invalid reset token"));

        // Check token expiry
        if (user.getPasswordResetTokenExpiry() == null ||
                user.getPasswordResetTokenExpiry().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("Reset token has expired");
        }

        // Update password
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setPasswordResetToken(null);
        user.setPasswordResetTokenExpiry(null);
        user.setPasswordChangedAt(LocalDateTime.now());
        user.setFailedLoginAttempts(0);
        user.setIsLocked(false);

        userRepository.save(user);

        log.info("Password reset successfully for user: {}", user.getUsername());
    }

    /**
     * Validate reset token
     */
    @Transactional(readOnly = true)
    public boolean validateResetToken(String token) {
        return userRepository.findAll().stream()
                .anyMatch(u -> token.equals(u.getPasswordResetToken()) &&
                        u.getPasswordResetTokenExpiry() != null &&
                        u.getPasswordResetTokenExpiry().isAfter(LocalDateTime.now()));
    }

    /**
     * Tạo user mới từ internal service (employee-service)
     * Tự động generate password reset link
     * 
     * @param request Thông tin user cần tạo
     * @return CreateUserInternalResponse với userId và reset link
     */
    @Transactional
    public CreateUserInternalResponse createUserInternal(CreateUserInternalRequest request) {
        log.info("Creating user internally for email: {}", request.getEmail());

        // Check email exists (not cached - always check fresh)
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email is already registered: " + request.getEmail());
        }

        // Generate username from email
        String username = request.getEmail().split("@")[0];
        int suffix = 1;
        String originalUsername = username;
        while (userRepository.existsByUsername(username)) {
            username = originalUsername + suffix++;
        }

        // Generate random password (sẽ không dùng, user sẽ set password qua reset link)
        String randomPassword = java.util.UUID.randomUUID().toString();

        // Create user
        User user = User.builder()
                .username(username)
                .email(request.getEmail())
                .password(passwordEncoder.encode(randomPassword)) // Random password, user sẽ đổi qua reset link
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .phoneNumber(request.getPhoneNumber())
                .isActive(true)
                .isLocked(false)
                .failedLoginAttempts(0)
                .passwordChangedAt(null) // Chưa đổi mật khẩu, sẽ đổi qua reset link
                .build();

        // Assign roles (default: EMPLOYEE)
        assignRolesToUser(user, request.getRoles());

        // Generate password reset token
        String resetToken = java.util.UUID.randomUUID().toString();
        user.setPasswordResetToken(resetToken);
        user.setPasswordResetTokenExpiry(LocalDateTime.now().plusDays(7)); // 7 days expiry

        // Save user
        user = userRepository.save(user);

        // Generate reset link
        // Format: {frontend_url}/reset-password?token={token}
        String resetLink = generatePasswordResetLink(resetToken);

        log.info("User created internally: userId={}, email={}", user.getId(), user.getEmail());

        return CreateUserInternalResponse.builder()
                .userId(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .passwordResetLink(resetLink)
                .build();
    }

    private void assignRolesToUser(User user, java.util.Set<String> requestedRoles) {
        if (requestedRoles == null || requestedRoles.isEmpty()) {
            Role employeeRole = roleRepository.findByName("EMPLOYEE")
                    .orElseThrow(() -> new RuntimeException("Default role EMPLOYEE not found"));
            user.addRole(employeeRole);
            return;
        }

        requestedRoles.stream()
                .filter(roleName -> roleName != null && !roleName.trim().isEmpty())
                .map(roleName -> roleName.trim().toUpperCase())
                .forEach(roleName -> {
                    Role role = roleRepository.findByName(roleName)
                            .orElseThrow(() -> new RuntimeException("Role not found: " + roleName));
                    user.addRole(role);
                });

        if (user.getRoles().isEmpty()) {
            Role employeeRole = roleRepository.findByName("EMPLOYEE")
                    .orElseThrow(() -> new RuntimeException("Default role EMPLOYEE not found"));
            user.addRole(employeeRole);
        }
    }

    /**
     * Generate password reset link với token
     */
    private String generatePasswordResetLink(String token) {
        return frontendUrl + "/reset-password?token=" + token;
    }

    /**
     * Xử lý failed login
     */
    private void handleFailedLogin(String usernameOrEmail) {
        userRepository.findByUsernameOrEmail(usernameOrEmail).ifPresent(user -> {
            user.setFailedLoginAttempts(user.getFailedLoginAttempts() + 1);

            // Lock account after 5 failed attempts
            if (user.getFailedLoginAttempts() >= 5) {
                user.setIsLocked(true);
                log.warn("User account locked due to multiple failed login attempts: {}", user.getUsername());
            }

            userRepository.save(user);

            // Evict cache after update
            evictUserCache(user.getEmail(), user.getUsername());
        });
    }

    /**
     * Get user by username or email (cached)
     */
    @Cacheable(value = "users", key = "'username_or_email:' + (#usernameOrEmail != null ? #usernameOrEmail.toLowerCase() : 'null')", unless = "#result == null || #usernameOrEmail == null")
    public User getUserByUsernameOrEmail(String usernameOrEmail) {
        return userRepository.findByIdWithRolesAndPermissions(
                userRepository.findByUsernameOrEmail(usernameOrEmail)
                        .orElseThrow(() -> new RuntimeException("User not found"))
                        .getId())
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    /**
     * Get user by username (cached)
     */
    @Cacheable(value = "users", key = "'username:' + (#username != null ? #username.toLowerCase() : 'null')", unless = "#result == null || #username == null")
    public User getUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .map(u -> userRepository.findByIdWithRolesAndPermissions(u.getId())
                        .orElse(u))
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    /**
     * Get user by email (cached)
     */
    @Cacheable(value = "users", key = "'email:' + (#email != null ? #email.toLowerCase() : 'null')", unless = "#result == null || #email == null")
    public User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .map(u -> userRepository.findByIdWithRolesAndPermissions(u.getId())
                        .orElse(u))
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    /**
     * Evict user cache
     * Evicts all user cache entries to ensure consistency
     */
    @CacheEvict(value = "users", allEntries = true)
    public void evictUserCache(String email, String username) {
        log.debug("Evicting user cache for email: {}, username: {}", email, username);
    }
}
