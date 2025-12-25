package com.godteam.services.employeeservice.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * Service để gửi email
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:godspaauth@gmail.com}")
    private String fromEmail;

    @Value("${app.frontend-url:http://localhost:3000}")
    private String frontendUrl;

    /**
     * Gửi email chào mừng với password reset link cho nhân viên mới
     * 
     * @param toEmail   Email người nhận
     * @param firstName Tên nhân viên
     * @param lastName  Họ nhân viên
     * @param username  Username để đăng nhập
     * @param resetLink Link để set password
     */
    @Async
    public void sendWelcomeEmailWithResetLink(String toEmail, String firstName, String lastName,
            String username, String resetLink) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(toEmail);
            message.setSubject("Chào mừng đến với HRMS - Thiết lập mật khẩu");

            // Tên đầy đủ theo cách Việt Nam (họ trước, tên sau)
            String fullName = (lastName != null ? lastName : "") + " " + (firstName != null ? firstName : "");
            fullName = fullName.trim();
            if (fullName.isEmpty()) {
                fullName = "Nhân viên";
            }

            String emailBody = String.format(
                    "Xin chào %s,\n\n" +
                            "Tài khoản HRMS của bạn đã được tạo thành công!\n\n" +
                            "Thông tin đăng nhập:\n" +
                            "- Username: %s\n" +
                            "- Email: %s\n\n" +
                            "⚠️ VUI LÒNG THIẾT LẬP MẬT KHẨU NGAY:\n" +
                            "Nhấp vào link sau để thiết lập mật khẩu của bạn (link có hiệu lực trong 7 ngày):\n" +
                            "%s\n\n" +
                            "Sau khi thiết lập mật khẩu, bạn có thể đăng nhập vào hệ thống.\n\n" +
                            "Nếu bạn không yêu cầu tài khoản này, vui lòng liên hệ bộ phận HR.\n\n" +
                            "Trân trọng,\n" +
                            "HRMS Team",
                    fullName, username, toEmail, resetLink);

            message.setText(emailBody);

            mailSender.send(message);
            log.info("Welcome email sent successfully to: {}", toEmail);

        } catch (Exception e) {
            log.error("Failed to send welcome email to: {}", toEmail, e);
            // Không throw exception để không ảnh hưởng đến việc tạo employee
        }
    }
}
