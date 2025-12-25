package com.godteam.services.notificationservice.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.godteam.services.notificationservice.client.EmployeeServiceClient;
import com.godteam.services.notificationservice.client.LeaveServiceClient;
import com.godteam.services.notificationservice.dto.LeaveRequestParseResult;
import com.godteam.services.notificationservice.entity.EmailLeaveRequest;
import com.godteam.services.notificationservice.exception.LeaveRequestConflictException;
import com.godteam.services.notificationservice.repository.EmailLeaveRequestRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Main service to orchestrate email leave request parsing
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailLeaveParserService {

    private final EmailReaderService emailReaderService;
    private final GeminiAIService geminiAIService;
    private final EmailService emailService;
    private final EmployeeServiceClient employeeServiceClient;
    private final LeaveServiceClient leaveServiceClient;
    private final EmailLeaveRequestRepository emailLeaveRequestRepository;
    private final ObjectMapper objectMapper;

    /**
     * Process all unread emails
     */
    @Transactional
    public void processUnreadEmails() {
        log.info("Starting to process unread emails...");

        List<EmailReaderService.EmailMessage> emails = emailReaderService.getUnreadEmails();

        if (emails.isEmpty()) {
            log.debug("No unread emails found");
            return;
        }

        log.info("Found {} unread email(s) to process", emails.size());

        for (EmailReaderService.EmailMessage email : emails) {
            try {
                processEmail(email);
            } catch (Exception e) {
                log.error("Failed to process email {}: {}", email.getMessageId(), e.getMessage(), e);
            }
        }

        log.info("Finished processing unread emails");
    }

    /**
     * Process a single email
     */
    @Transactional
    public void processEmail(EmailReaderService.EmailMessage emailMessage) {
        String messageId = emailMessage.getMessageId();
        String senderEmail = extractEmailAddress(emailMessage.getFrom());

        log.info("Processing email: messageId={}, from={}, subject={}",
                messageId, senderEmail, emailMessage.getSubject());

        // Check if already processed
        if (emailLeaveRequestRepository.existsByEmailMessageId(messageId)) {
            log.info("Email already processed, skipping: {}", messageId);
            return;
        }

        // Create email record
        EmailLeaveRequest emailRecord = EmailLeaveRequest.builder()
                .emailMessageId(messageId)
                .senderEmail(senderEmail)
                .emailSubject(emailMessage.getSubject())
                .emailContent(emailMessage.getContent())
                .status("PENDING")
                .build();

        try {
            // 1. Parse with AI
            LeaveRequestParseResult parseResult = geminiAIService.parseEmailContent(emailMessage.getContent());

            // Save parsed data
            emailRecord.setParsedData(objectMapper.writeValueAsString(parseResult));
            emailRecord.setConfidence(parseResult.getConfidence());

            // 2. Check if it's a leave request
            if (!Boolean.TRUE.equals(parseResult.getIsLeaveRequest())) {
                log.info("Email is not a leave request, skipping: {}", messageId);
                emailRecord.setStatus("FAILED");
                emailRecord.setErrorMessage("Not a leave request");
                emailLeaveRequestRepository.save(emailRecord);
                return;
            }

            // 3. Find employee by email
            Long employeeId = findEmployeeByEmail(senderEmail);
            if (employeeId == null) {
                log.warn("Employee not found for email: {}", senderEmail);
                emailRecord.setStatus("FAILED");
                emailRecord.setErrorMessage("Employee not found for email: " + senderEmail);
                emailLeaveRequestRepository.save(emailRecord);
                return;
            }

            emailRecord.setEmployeeId(employeeId);

            // 4. Check for missing required fields
            if (parseResult.hasMissingRequiredFields()) {
                log.warn("Missing required fields in email from: {}", senderEmail);

                List<String> missingFields = parseResult.getMissingFields();
                emailRecord.setMissingFields(missingFields.toArray(new String[0]));
                emailRecord.setStatus("MISSING_INFO");

                // Send missing info response email
                sendMissingInfoResponseEmail(senderEmail, employeeId, parseResult, emailMessage.getContent());

                emailRecord.setResponseEmailSent(true);
                emailRecord.setResponseSentAt(LocalDateTime.now());
                emailLeaveRequestRepository.save(emailRecord);
                return;
            }

            // 5. Check confidence
            if (parseResult.isLowConfidence()) {
                log.warn("Low confidence ({}) for email from: {}",
                        parseResult.getConfidence(), senderEmail);

                emailRecord.setStatus("NEEDS_REVIEW");

                // Still send missing info email (even if fields are present, confidence is low)
                sendMissingInfoResponseEmail(senderEmail, employeeId, parseResult, emailMessage.getContent());

                emailRecord.setResponseEmailSent(true);
                emailRecord.setResponseSentAt(LocalDateTime.now());
                emailLeaveRequestRepository.save(emailRecord);
                return;
            }

            // 6. All good - create leave request
            Long leaveRequestId = null;
            try {
                leaveRequestId = createLeaveRequestFromParsedData(employeeId, parseResult);
            } catch (LeaveRequestConflictException conflictException) {
                log.warn("Leave request conflict for employee {}: {}", employeeId, conflictException.getMessage());
                emailRecord.setStatus("CONFLICT");
                emailRecord.setErrorMessage(conflictException.getMessage());
                sendConflictEmail(senderEmail, employeeId, parseResult);
                emailRecord.setResponseEmailSent(true);
                emailRecord.setResponseSentAt(LocalDateTime.now());
                emailLeaveRequestRepository.save(emailRecord);
                return;
            }

            if (leaveRequestId != null) {
                emailRecord.setLeaveRequestId(leaveRequestId);
                emailRecord.setStatus("PROCESSED");
                emailRecord.setProcessedAt(LocalDateTime.now());

                // Send confirmation email
                sendConfirmationEmail(senderEmail, employeeId, leaveRequestId);
            } else {
                emailRecord.setStatus("FAILED");
                emailRecord.setErrorMessage("Failed to create leave request");
            }

            emailLeaveRequestRepository.save(emailRecord);
            log.info("Successfully processed email: messageId={}, leaveRequestId={}",
                    messageId, leaveRequestId);

        } catch (Exception e) {
            log.error("Error processing email {}: {}", messageId, e.getMessage(), e);
            emailRecord.setStatus("FAILED");
            emailRecord.setErrorMessage(e.getMessage());
            emailLeaveRequestRepository.save(emailRecord);
        }
    }

    /**
     * Find employee by email
     * Uses Employee Service client to find employee
     */
    private Long findEmployeeByEmail(String email) {
        try {
            return employeeServiceClient.findEmployeeByEmail(email);
        } catch (Exception e) {
            log.error("Failed to find employee by email {}: {}", email, e.getMessage(), e);
            return null;
        }
    }

    /**
     * Create leave request from parsed data
     */
    private Long createLeaveRequestFromParsedData(Long employeeId, LeaveRequestParseResult parseResult) {
        try {
            // Find leave type ID
            Long leaveTypeId = leaveServiceClient.findLeaveTypeIdByName(parseResult.getLeaveType());

            // Create leave request
            Long leaveRequestId = leaveServiceClient.createLeaveRequest(
                    employeeId,
                    leaveTypeId,
                    parseResult.getStartDate(),
                    parseResult.getEndDate(),
                    parseResult.getReason());

            return leaveRequestId;
        } catch (LeaveRequestConflictException conflictException) {
            throw conflictException;
        } catch (Exception e) {
            log.error("Failed to create leave request: {}", e.getMessage(), e);
            return null;
        }
    }

    /**
     * Send missing info response email
     */
    private void sendMissingInfoResponseEmail(String senderEmail, Long employeeId,
            LeaveRequestParseResult parseResult,
            String originalEmailContent) {
        try {
            // Get employee name
            Map<String, String> employeeInfo = employeeServiceClient.getEmployeeFullInfo(employeeId);
            String employeeName = employeeInfo != null ? employeeInfo.get("employeeName") : null;

            List<String> missingFields = parseResult.getMissingFields();

            String subject = "Cần bổ sung thông tin cho đơn xin nghỉ phép";
            String htmlContent = emailService.generateMissingInfoEmailTemplate(
                    employeeName,
                    missingFields,
                    originalEmailContent);

            emailService.sendHtmlEmail(senderEmail, employeeName != null ? employeeName : "Nhân viên",
                    subject, htmlContent);

            log.info("Missing info response email sent to: {} ({})", employeeName, senderEmail);
        } catch (Exception e) {
            log.error("Failed to send missing info response email to {}: {}",
                    senderEmail, e.getMessage(), e);
            // Don't throw - email failure shouldn't block processing
        }
    }

    /**
     * Send confirmation email
     */
    private void sendConfirmationEmail(String senderEmail, Long employeeId, Long leaveRequestId) {
        try {
            Map<String, String> employeeInfo = employeeServiceClient.getEmployeeFullInfo(employeeId);
            String employeeName = employeeInfo != null ? employeeInfo.get("employeeName") : null;

            String subject = "Đơn xin nghỉ phép đã được tiếp nhận";
            String message = String.format(
                    "Hệ thống đã tiếp nhận đơn xin nghỉ phép của bạn.\n\n" +
                            "Mã đơn: %d\n\n" +
                            "Đơn của bạn đang chờ phê duyệt. Bạn sẽ nhận được thông báo khi có kết quả.",
                    leaveRequestId);

            emailService.sendSimpleEmail(senderEmail, employeeName != null ? employeeName : "Nhân viên",
                    subject, message);

            log.info("Confirmation email sent to: {} ({})", employeeName, senderEmail);
        } catch (Exception e) {
            log.error("Failed to send confirmation email to {}: {}",
                    senderEmail, e.getMessage(), e);
        }
    }

    /**
     * Send email thông báo lịch nghỉ bị trùng
     */
    private void sendConflictEmail(String senderEmail, Long employeeId, LeaveRequestParseResult parseResult) {
        try {
            Map<String, String> employeeInfo = employeeServiceClient.getEmployeeFullInfo(employeeId);
            String employeeName = employeeInfo != null ? employeeInfo.get("employeeName") : null;

            String htmlContent = emailService.generateConflictEmailTemplate(
                    employeeName,
                    parseResult.getStartDate() != null ? parseResult.getStartDate().toString() : null,
                    parseResult.getEndDate() != null ? parseResult.getEndDate().toString() : null);

            emailService.sendHtmlEmail(
                    senderEmail,
                    employeeName != null ? employeeName : "Nhân viên",
                    "Không thể tạo đơn nghỉ phép vì bị trùng lịch",
                    htmlContent);

            log.info("Conflict notification email sent to: {} ({})", employeeName, senderEmail);
        } catch (Exception e) {
            log.error("Failed to send conflict notification email to {}: {}", senderEmail, e.getMessage(), e);
        }
    }

    /**
     * Extract email address from "Name <email@domain.com>" format
     */
    private String extractEmailAddress(String from) {
        if (from == null || from.isEmpty()) {
            return "";
        }

        // Check if contains < >
        int start = from.indexOf('<');
        int end = from.indexOf('>');

        if (start >= 0 && end > start) {
            return from.substring(start + 1, end).trim();
        }

        // Otherwise, return as is
        return from.trim();
    }
}
