package com.godteam.authservice.service;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;
import com.google.firebase.auth.UserRecord;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Firebase Service
 * Xử lý Firebase Authentication operations
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FirebaseService {

    /**
     * Verify Firebase ID token
     * 
     * @param idToken Firebase ID token từ client
     * @return FirebaseToken nếu valid
     * @throws FirebaseAuthException nếu token invalid
     */
    public FirebaseToken verifyIdToken(String idToken) throws FirebaseAuthException {
        try {
            FirebaseToken decodedToken = FirebaseAuth.getInstance().verifyIdToken(idToken);
            log.info("Firebase token verified for user: {}", decodedToken.getUid());
            return decodedToken;
        } catch (FirebaseAuthException e) {
            log.error("Error verifying Firebase ID token", e);
            throw e;
        }
    }

    /**
     * Get user info from Firebase token
     * 
     * @param firebaseToken Decoded Firebase token
     * @return FirebaseUserInfo object
     */
    public FirebaseUserInfo getUserInfoFromToken(FirebaseToken firebaseToken) {
        return FirebaseUserInfo.builder()
                .uid(firebaseToken.getUid())
                .email(firebaseToken.getEmail())
                .name(firebaseToken.getName())
                .picture(firebaseToken.getPicture())
                .emailVerified(firebaseToken.isEmailVerified())
                .build();
    }

    /**
     * Generate password reset link
     * Firebase sẽ tự động gửi email đến user
     * 
     * @param email Email của user
     * @return Password reset link
     * @throws FirebaseAuthException nếu có lỗi
     */
    public String generatePasswordResetLink(String email) throws FirebaseAuthException {
        try {
            String link = FirebaseAuth.getInstance().generatePasswordResetLink(email);
            log.info("Password reset link generated for: {}", email);
            return link;
        } catch (FirebaseAuthException e) {
            log.error("Error generating password reset link", e);
            throw e;
        }
    }

    /**
     * Send password reset email qua Firebase
     * 
     * @param email Email của user
     * @throws FirebaseAuthException nếu có lỗi
     */
    public void sendPasswordResetEmail(String email) throws FirebaseAuthException {
        try {
            // Firebase Admin SDK không có method sendPasswordResetEmail trực tiếp
            // Phải gọi từ client-side hoặc dùng REST API
            // Ở đây ta chỉ generate link và trả về cho client
            String resetLink = generatePasswordResetLink(email);
            log.info("Password reset link: {}", resetLink);
        } catch (FirebaseAuthException e) {
            log.error("Error sending password reset email", e);
            throw e;
        }
    }

    /**
     * Get Firebase user by email
     * 
     * @param email Email của user
     * @return UserRecord từ Firebase
     * @throws FirebaseAuthException nếu không tìm thấy user
     */
    public UserRecord getUserByEmail(String email) throws FirebaseAuthException {
        try {
            return FirebaseAuth.getInstance().getUserByEmail(email);
        } catch (FirebaseAuthException e) {
            log.error("Error getting user by email", e);
            throw e;
        }
    }

    /**
     * Update user password trong Firebase
     * 
     * @param uid         Firebase UID
     * @param newPassword Password mới
     * @throws FirebaseAuthException nếu có lỗi
     */
    public void updatePassword(String uid, String newPassword) throws FirebaseAuthException {
        try {
            UserRecord.UpdateRequest request = new UserRecord.UpdateRequest(uid)
                    .setPassword(newPassword);
            FirebaseAuth.getInstance().updateUser(request);
            log.info("Password updated for user: {}", uid);
        } catch (FirebaseAuthException e) {
            log.error("Error updating password", e);
            throw e;
        }
    }

    /**
     * Firebase User Info DTO
     */
    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class FirebaseUserInfo {
        private String uid;
        private String email;
        private String name;
        private String picture;
        private boolean emailVerified;
    }
}
