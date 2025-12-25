package com.godteam.services.notificationservice.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;

/**
 * Email Service for sending notifications via email
 * Supports HTML email templates
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    private static final String FROM_EMAIL = "noreply@hrms.company.com";
    private static final String FROM_NAME = "GODCosmetics - Hệ thống quản lý nhân sự của GOD";

    /**
     * Send simple text email
     */
    public void sendSimpleEmail(String toEmail, String toName, String subject, String message) {
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, StandardCharsets.UTF_8.name());

            helper.setFrom(FROM_EMAIL, FROM_NAME);
            helper.setTo(toEmail);
            helper.setSubject(subject);
            helper.setText(message, false); // false = plain text

            mailSender.send(mimeMessage);
            log.info("Email sent successfully to: {} ({})", toName, toEmail);
        } catch (MessagingException | UnsupportedEncodingException e) {
            log.error("Failed to send email to {} ({}): {}", toName, toEmail, e.getMessage(), e);
            throw new RuntimeException("Failed to send email: " + e.getMessage(), e);
        }
    }

    /**
     * Send HTML email
     */
    public void sendHtmlEmail(String toEmail, String toName, String subject, String htmlContent) {
        try {
            MimeMessage mimeMessage = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, true, StandardCharsets.UTF_8.name());

            helper.setFrom(FROM_EMAIL, FROM_NAME);
            helper.setTo(toEmail);
            helper.setSubject(subject);
            helper.setText(htmlContent, true); // true = HTML

            mailSender.send(mimeMessage);
            log.info("HTML email sent successfully to: {} ({})", toName, toEmail);
        } catch (MessagingException | UnsupportedEncodingException e) {
            log.error("Failed to send HTML email to {} ({}): {}", toName, toEmail, e.getMessage(), e);
            throw new RuntimeException("Failed to send email: " + e.getMessage(), e);
        }
    }

    /**
     * Generate HTML email template for leave request approved
     */
    public String generateLeaveApprovedEmailTemplate(String employeeName, String leaveType,
            String startDate, String endDate,
            Integer totalDays, String approverComments) {
        return """
                <!DOCTYPE html>
                <html>
                <head>
                    <meta charset="UTF-8">
                    <style>
                        body { font-family: Arial, sans-serif; line-height: 1.6; color: #333; }
                        .container { max-width: 600px; margin: 0 auto; padding: 20px; }
                        .header { background-color: #4CAF50; color: white; padding: 20px; text-align: center; border-radius: 5px 5px 0 0; }
                        .content { background-color: #f9f9f9; padding: 20px; border-radius: 0 0 5px 5px; }
                        .info-box { background-color: white; padding: 15px; margin: 15px 0; border-left: 4px solid #4CAF50; }
                        .footer { text-align: center; margin-top: 20px; color: #666; font-size: 12px; }
                    </style>
                </head>
                <body>
                    <div class="container">
                        <div class="header">
                            <h2>✅ Đơn nghỉ phép đã được duyệt</h2>
                        </div>
                        <div class="content">
                            <p>Xin chào <strong>%s</strong>,</p>
                            <p>Đơn xin nghỉ phép của bạn đã được duyệt bởi quản lý:</p>
                            <div class="info-box">
                                <p><strong>Loại nghỉ:</strong> %s</p>
                                <p><strong>Từ ngày:</strong> %s</p>
                                <p><strong>Đến ngày:</strong> %s</p>
                                <p><strong>Số ngày:</strong> %d ngày</p>
                                %s
                            </div>
                            <p>Vui lòng sắp xếp công việc và thông báo cho đồng nghiệp trước khi nghỉ.</p>
                            <p>Trân trọng,<br>Hệ thống HRMS</p>
                        </div>
                        <div class="footer">
                            <p>Email này được gửi tự động từ hệ thống HRMS. Vui lòng không trả lời email này.</p>
                        </div>
                    </div>
                </body>
                </html>
                """
                .formatted(
                        employeeName,
                        leaveType != null ? leaveType : "Nghỉ phép",
                        startDate,
                        endDate,
                        totalDays != null ? totalDays : 0,
                        approverComments != null && !approverComments.isEmpty()
                                ? "<p><strong>Ghi chú:</strong> " + approverComments + "</p>"
                                : "");
    }

    /**
     * Generate HTML email template for leave request rejected
     */
    public String generateLeaveRejectedEmailTemplate(String employeeName, String leaveType,
            String startDate, String endDate,
            String rejectionReason) {
        return """
                <!DOCTYPE html>
                <html>
                <head>
                    <meta charset="UTF-8">
                    <style>
                        body { font-family: Arial, sans-serif; line-height: 1.6; color: #333; }
                        .container { max-width: 600px; margin: 0 auto; padding: 20px; }
                        .header { background-color: #ff9800; color: white; padding: 20px; text-align: center; border-radius: 5px 5px 0 0; }
                        .content { background-color: #f9f9f9; padding: 20px; border-radius: 0 0 5px 5px; }
                        .info-box { background-color: white; padding: 15px; margin: 15px 0; border-left: 4px solid #ff9800; }
                        .reason-box { background-color: #fff3cd; padding: 15px; margin: 15px 0; border-left: 4px solid #ff9800; }
                        .footer { text-align: center; margin-top: 20px; color: #666; font-size: 12px; }
                    </style>
                </head>
                <body>
                    <div class="container">
                        <div class="header">
                            <h2>⚠️ Đơn nghỉ phép đã bị từ chối</h2>
                        </div>
                        <div class="content">
                            <p>Xin chào <strong>%s</strong>,</p>
                            <p>Đơn xin nghỉ phép của bạn đã bị từ chối:</p>
                            <div class="info-box">
                                <p><strong>Loại nghỉ:</strong> %s</p>
                                <p><strong>Từ ngày:</strong> %s</p>
                                <p><strong>Đến ngày:</strong> %s</p>
                            </div>
                            <div class="reason-box">
                                <p><strong>Lý do từ chối:</strong></p>
                                <p>%s</p>
                            </div>
                            <p>Vui lòng liên hệ quản lý nếu có thắc mắc hoặc muốn trao đổi thêm.</p>
                            <p>Trân trọng,<br>Hệ thống HRMS</p>
                        </div>
                        <div class="footer">
                            <p>Email này được gửi tự động từ hệ thống HRMS. Vui lòng không trả lời email này.</p>
                        </div>
                    </div>
                </body>
                </html>
                """
                .formatted(
                        employeeName,
                        leaveType != null ? leaveType : "Nghỉ phép",
                        startDate,
                        endDate,
                        rejectionReason != null && !rejectionReason.isEmpty() ? rejectionReason
                                : "Không có lý do cụ thể");
    }

    /**
     * Generate HTML email template for missing information response
     * Used when AI detects missing required fields in leave request email
     */
    public String generateMissingInfoEmailTemplate(
            String employeeName,
            java.util.List<String> missingFields,
            String originalEmailContent) {

        StringBuilder missingFieldsList = new StringBuilder();
        for (String field : missingFields) {
            missingFieldsList.append("<li>").append(field).append("</li>");
        }

        return """
                <!DOCTYPE html>
                <html>
                <head>
                    <meta charset="UTF-8">
                    <style>
                        body { font-family: Arial, sans-serif; line-height: 1.6; color: #333; }
                        .container { max-width: 600px; margin: 0 auto; padding: 20px; }
                        .header { background-color: #2196F3; color: white; padding: 20px; text-align: center; border-radius: 5px 5px 0 0; }
                        .content { background-color: #f9f9f9; padding: 20px; border-radius: 0 0 5px 5px; }
                        .warning-box { background-color: #fff3cd; padding: 15px; margin: 15px 0; border-left: 4px solid #ffc107; }
                        .info-box { background-color: white; padding: 15px; margin: 15px 0; border-left: 4px solid #2196F3; }
                        .example-box { background-color: #e3f2fd; padding: 15px; margin: 15px 0; border-radius: 5px; }
                        .footer { text-align: center; margin-top: 20px; color: #666; font-size: 12px; }
                        ul { margin: 10px 0; padding-left: 20px; }
                    </style>
                </head>
                <body>
                    <div class="container">
                        <div class="header">
                            <h2>ℹ️ Cần Bổ Sung Thông Tin</h2>
                        </div>
                        <div class="content">
                            <p>Xin chào <strong>%s</strong>,</p>
                            <p>Hệ thống đã nhận được email xin nghỉ phép của bạn, tuy nhiên còn thiếu một số thông tin cần thiết:</p>

                            <div class="warning-box">
                                <p><strong>Thông tin còn thiếu:</strong></p>
                                <ul>
                                    %s
                                </ul>
                            </div>

                            <div class="info-box">
                                <p><strong>Vui lòng gửi lại email với đầy đủ thông tin sau:</strong></p>
                                <ul>
                                    <li><strong>Ngày bắt đầu nghỉ:</strong> (Ví dụ: 25/11/2025 hoặc thứ 2 tuần sau)</li>
                                    <li><strong>Ngày kết thúc nghỉ:</strong> (Ví dụ: 27/11/2025 hoặc đến hết tuần)</li>
                                    <li><strong>Lý do nghỉ phép:</strong> (Ví dụ: Về quê, ốm, việc gia đình...)</li>
                                </ul>
                            </div>

                            <div class="example-box">
                                <p><strong>📝 Ví dụ email đầy đủ:</strong></p>
                                <p style="font-style: italic; color: #555;">
                                    "Chị ơi, em xin nghỉ phép từ ngày 25/11/2025 đến ngày 27/11/2025
                                    (3 ngày) để về quê giải quyết việc gia đình. Cảm ơn chị!"
                                </p>
                            </div>

                            <p>Email gốc của bạn:</p>
                            <div style="background-color: #f5f5f5; padding: 10px; border-radius: 5px; font-style: italic;">
                                <p style="margin: 0; color: #666;">%s</p>
                            </div>

                            <p style="margin-top: 20px;">Sau khi bổ sung đầy đủ thông tin, hệ thống sẽ tự động tạo đơn xin nghỉ phép cho bạn.</p>
                            <p>Trân trọng,<br>Hệ thống HRMS</p>
                        </div>
                        <div class="footer">
                            <p>Email này được gửi tự động từ hệ thống HRMS. Vui lòng không trả lời email này.</p>
                        </div>
                    </div>
                </body>
                </html>
                """
                .formatted(
                        employeeName != null ? employeeName : "Nhân viên",
                        missingFieldsList.toString(),
                        originalEmailContent != null ? originalEmailContent : "");
    }

    /**
     * Generate HTML email template khi lịch nghỉ bị trùng
     */
    public String generateConflictEmailTemplate(
            String employeeName,
            String requestedStartDate,
            String requestedEndDate) {

        return """
                <!DOCTYPE html>
                <html>
                <head>
                    <meta charset="UTF-8">
                    <style>
                        body { font-family: Arial, sans-serif; line-height: 1.6; color: #333; }
                        .container { max-width: 600px; margin: 0 auto; padding: 20px; }
                        .header { background-color: #f44336; color: white; padding: 20px; text-align: center; border-radius: 5px 5px 0 0; }
                        .content { background-color: #f9f9f9; padding: 20px; border-radius: 0 0 5px 5px; }
                        .warning-box { background-color: #fff3cd; padding: 15px; margin: 15px 0; border-left: 4px solid #f44336; }
                        .footer { text-align: center; margin-top: 20px; color: #666; font-size: 12px; }
                    </style>
                </head>
                <body>
                    <div class="container">
                        <div class="header">
                            <h2>⚠️ Lịch nghỉ phép bị trùng</h2>
                        </div>
                        <div class="content">
                            <p>Xin chào <strong>%s</strong>,</p>
                            <p>Hệ thống chưa thể tạo đơn nghỉ phép do trong khoảng thời gian bạn yêu cầu hiện đang có một đơn nghỉ phép khác ở trạng thái <strong>đang chờ duyệt</strong> hoặc <strong>đã được duyệt</strong>.</p>

                            <div class="warning-box">
                                <p><strong>Thời gian bạn yêu cầu:</strong></p>
                                <ul>
                                    <li><strong>Từ ngày:</strong> %s</li>
                                    <li><strong>Đến ngày:</strong> %s</li>
                                </ul>
                                <p>Vui lòng kiểm tra lại lịch nghỉ hiện tại hoặc điều chỉnh ngày nghỉ phù hợp.</p>
                            </div>

                            <p>Nếu bạn cần thay đổi thông tin đơn nghỉ trước đó, vui lòng liên hệ bộ phận nhân sự hoặc quản lý trực tiếp.</p>
                            <p>Trân trọng,<br>Hệ thống HRMS</p>
                        </div>
                        <div class="footer">
                            <p>Email này được gửi tự động từ hệ thống HRMS. Vui lòng không trả lời email này.</p>
                        </div>
                    </div>
                </body>
                </html>
                """
                .formatted(
                        employeeName != null ? employeeName : "Nhân viên",
                        requestedStartDate != null ? requestedStartDate : "-",
                        requestedEndDate != null ? requestedEndDate : "-");
    }
}
