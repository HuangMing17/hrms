package com.godteam.services.payrollservice.service;

import com.godteam.services.payrollservice.client.EmployeeServiceClient;
import com.godteam.services.payrollservice.dto.email.EmailSendResult;
import com.godteam.services.payrollservice.dto.email.SendBulkEmailRequest;
import com.godteam.services.payrollservice.dto.email.SendEmailRequest;
import com.godteam.services.payrollservice.dto.email.SendEmailResponse;
import com.godteam.services.payrollservice.entity.Payroll;
import com.godteam.services.payrollservice.entity.PayrollEmailLog;
import com.godteam.services.payrollservice.entity.PayrollEmailLog.EmailStatus;
import com.godteam.services.payrollservice.repository.PayrollEmailLogRepository;
import com.godteam.services.payrollservice.repository.PayrollRepository;
import com.itextpdf.io.font.PdfEncodings;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.font.PdfFontFactory;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.borders.Border;
import com.itextpdf.layout.borders.SolidBorder;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Service để gửi email payslip với robust error handling
 * - Không throw exception khi gửi email failed
 * - Log tất cả attempts vào database
 * - Continue processing khi có email failed
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EmailService {

    private final JavaMailSender mailSender;
    private final PayrollRepository payrollRepository;
    private final PayrollEmailLogRepository emailLogRepository;
    private final EmployeeServiceClient employeeServiceClient;

    private static final String FROM_EMAIL = "noreply@hrms.company.com";
    private static final String BRAND_NAME = "GODCosmetics - Hệ thống quản lý nhân sự của GOD";
    private static final String FROM_NAME = BRAND_NAME;
    private static final String EMAIL_SIGNATURE = "Phòng Nhân sự - GODCosmetics";
    private static final String WINDOWS_FONT_PATH = System.getenv("WINDIR") != null
            ? System.getenv("WINDIR") + "\\Fonts\\arial.ttf"
            : null;
    private static final String LINUX_FONT_PATH = "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf";
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /**
     * Gửi email payslip cho một payroll
     * KHÔNG throw exception - return result với success/failure status
     */
    @Transactional
    public SendEmailResponse sendPayslipEmail(SendEmailRequest request) {
        log.info("Sending payslip email for payroll ID: {}", request.getPayrollId());

        SendEmailResponse response = SendEmailResponse.builder()
                .totalAttempted(0)
                .successCount(0)
                .failedCount(0)
                .results(new ArrayList<>())
                .build();

        try {
            // 1. Load payroll
            Payroll payroll = payrollRepository.findById(request.getPayrollId())
                    .orElseThrow(() -> new RuntimeException("Payroll not found: " + request.getPayrollId()));

            // 2. Send email với error handling
            EmailSendResult result = sendSingleEmail(payroll, request.getSentBy(),
                    request.getCustomSubject(), request.getCustomMessage());
            response.addResult(result);

        } catch (Exception e) {
            log.error("Error sending payslip email for payroll {}: {}", request.getPayrollId(), e.getMessage(), e);

            // Create failed result
            EmailSendResult failedResult = EmailSendResult.builder()
                    .payrollId(request.getPayrollId())
                    .success(false)
                    .errorMessage("System error: " + e.getMessage())
                    .build();
            response.addResult(failedResult);
        }

        response.generateMessage();
        log.info("Email sending completed. Success: {}/{}", response.getSuccessCount(), response.getTotalAttempted());

        return response;
    }

    /**
     * Gửi email payslip hàng loạt
     * KHÔNG throw exception - continue processing khi có email failed
     */
    @Transactional
    public SendEmailResponse sendBulkPayslipEmails(SendBulkEmailRequest request) {
        log.info("Sending bulk payslip emails for {} payrolls", request.getPayrollIds().size());

        SendEmailResponse response = SendEmailResponse.builder()
                .totalAttempted(0)
                .successCount(0)
                .failedCount(0)
                .results(new ArrayList<>())
                .build();

        // Load tất cả payrolls trước
        List<Payroll> payrolls = new ArrayList<>();
        for (Long payrollId : request.getPayrollIds()) {
            Payroll payroll = payrollRepository.findById(payrollId).orElse(null);
            if (payroll != null) {
                payrolls.add(payroll);
            } else {
                log.warn("Payroll not found: {}. Skipping.", payrollId);
                EmailSendResult failedResult = EmailSendResult.builder()
                        .payrollId(payrollId)
                        .success(false)
                        .errorMessage("Payroll not found")
                        .build();
                response.addResult(failedResult);
            }
        }

        // Batch load employee info để tránh N+1 problem
        Set<Long> employeeIds = payrolls.stream()
                .map(Payroll::getEmployeeId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, Map<String, String>> employeeInfoMap = batchLoadEmployeeFullInfo(employeeIds);

        // Process từng payroll - KHÔNG stop khi có error
        for (Payroll payroll : payrolls) {
            try {
                // Send email với error handling, sử dụng batch-loaded employee info
                EmailSendResult result = sendSingleEmail(payroll, request.getSentBy(),
                        request.getCustomSubject(), request.getCustomMessage(), employeeInfoMap);
                response.addResult(result);

            } catch (Exception e) {
                log.error("Error processing payroll {}: {}", payroll.getId(), e.getMessage(), e);

                // Create failed result và CONTINUE
                EmailSendResult failedResult = EmailSendResult.builder()
                        .payrollId(payroll.getId())
                        .success(false)
                        .errorMessage("System error: " + e.getMessage())
                        .build();
                response.addResult(failedResult);
            }
        }

        response.generateMessage();
        log.info("Bulk email sending completed. Success: {}/{}", response.getSuccessCount(),
                response.getTotalAttempted());

        return response;
    }

    /**
     * Batch load employee full info để tránh N+1 problem
     * Chỉ gọi API một lần cho mỗi unique employee ID
     */
    private Map<Long, Map<String, String>> batchLoadEmployeeFullInfo(Set<Long> employeeIds) {
        Map<Long, Map<String, String>> employeeInfoMap = new HashMap<>();
        for (Long employeeId : employeeIds) {
            try {
                Map<String, String> info = employeeServiceClient.getEmployeeFullInfo(employeeId);
                if (info != null) {
                    employeeInfoMap.put(employeeId, info);
                }
            } catch (Exception e) {
                log.warn("Failed to fetch employee full info for employeeId {}: {}", employeeId, e.getMessage());
            }
        }
        log.debug("Batch loaded employee full info for {} unique employees", employeeInfoMap.size());
        return employeeInfoMap;
    }

    /**
     * Send single email với robust error handling (single email - không batch load)
     * KHÔNG throw exception - return result với success/failure status
     */
    private EmailSendResult sendSingleEmail(Payroll payroll, Long sentBy, String customSubject, String customMessage) {
        Long payrollId = payroll.getId();
        Long employeeId = payroll.getEmployeeId();

        // Fetch employee info từ Employee Service (single call)
        Map<String, String> employeeInfo;
        try {
            employeeInfo = employeeServiceClient.getEmployeeFullInfo(employeeId);
        } catch (Exception e) {
            log.error("Failed to fetch employee info for employeeId: {}", employeeId, e);
            return EmailSendResult.builder()
                    .payrollId(payrollId)
                    .employeeId(employeeId)
                    .success(false)
                    .errorMessage("Failed to fetch employee information: " + e.getMessage())
                    .build();
        }

        return sendSingleEmailWithInfo(payroll, sentBy, customSubject, customMessage, employeeInfo);
    }

    /**
     * Send single email với robust error handling (overloaded với batch-loaded data)
     * KHÔNG throw exception - return result với success/failure status
     */
    private EmailSendResult sendSingleEmail(Payroll payroll, Long sentBy, String customSubject, 
                                           String customMessage, Map<Long, Map<String, String>> employeeInfoMap) {
        Long payrollId = payroll.getId();
        Long employeeId = payroll.getEmployeeId();

        // Sử dụng batch-loaded employee info
        Map<String, String> employeeInfo = employeeInfoMap.get(employeeId);

        return sendSingleEmailWithInfo(payroll, sentBy, customSubject, customMessage, employeeInfo);
    }

    /**
     * Helper method để gửi email với employee info đã có sẵn
     */
    private EmailSendResult sendSingleEmailWithInfo(Payroll payroll, Long sentBy, String customSubject,
                                                   String customMessage, Map<String, String> employeeInfo) {
        Long payrollId = payroll.getId();
        Long employeeId = payroll.getEmployeeId();

        if (employeeInfo == null || employeeInfo.isEmpty()) {
            log.error("Employee info is null or empty for employeeId: {}", employeeId);
            return EmailSendResult.builder()
                    .payrollId(payrollId)
                    .employeeId(employeeId)
                    .success(false)
                    .errorMessage("Failed to fetch employee information")
                    .build();
        }

        String employeeName = employeeInfo.get("employeeName");
        String employeeCode = employeeInfo.get("employeeCode");
        String employeeEmail = employeeInfo.get("email");
        String departmentName = employeeInfo.get("departmentName");
        String positionTitle = employeeInfo.get("positionTitle");

        log.info("Attempting to send email to: {} ({}) - {}", employeeName, employeeCode, employeeEmail);

        // Create email log với status PENDING
        PayrollEmailLog emailLog = PayrollEmailLog.builder()
                .payrollId(payrollId)
                .employeeId(employeeId)
                .recipientEmail(employeeEmail)
                .employeeName(employeeName)
                .subject(customSubject != null ? customSubject : generateDefaultSubject(payroll, employeeName))
                .status(EmailStatus.PENDING)
                .sentBy(sentBy)
                .build();

        try {
            // Validate email address
            if (employeeEmail == null || employeeEmail.trim().isEmpty()) {
                throw new IllegalArgumentException("Employee email is empty");
            }

            if (!isValidEmail(employeeEmail)) {
                throw new IllegalArgumentException("Invalid email format: " + employeeEmail);
            }

            // Generate PDF payslip
            byte[] pdfBytes = generatePayslipPdf(payroll, employeeName, employeeCode, departmentName, positionTitle);

            // Send email
            sendEmailWithAttachment(employeeEmail, employeeName, employeeCode, payroll, pdfBytes, customSubject,
                    customMessage);

            // Update log status to SENT
            emailLog.setStatus(EmailStatus.SENT);
            emailLog.setSentAt(LocalDateTime.now());
            emailLogRepository.save(emailLog);

            log.info("Successfully sent email to: {} ({})", employeeName, employeeEmail);

            return EmailSendResult.builder()
                    .payrollId(payrollId)
                    .employeeId(employeeId)
                    .employeeName(employeeName)
                    .email(employeeEmail)
                    .success(true)
                    .emailLogId(emailLog.getId())
                    .build();

        } catch (Exception e) {
            // Log error và update status to FAILED
            log.error("Failed to send email to {} ({}): {}", employeeName, employeeEmail, e.getMessage());

            emailLog.setStatus(EmailStatus.FAILED);
            emailLog.setErrorMessage(e.getMessage());
            emailLog.setSentAt(LocalDateTime.now());
            emailLogRepository.save(emailLog);

            return EmailSendResult.builder()
                    .payrollId(payrollId)
                    .employeeId(employeeId)
                    .employeeName(employeeName)
                    .email(employeeEmail)
                    .success(false)
                    .errorMessage(e.getMessage())
                    .emailLogId(emailLog.getId())
                    .build();
        }
    }

    /**
     * Validate email format
     */
    private boolean isValidEmail(String email) {
        if (email == null || email.trim().isEmpty()) {
            return false;
        }
        // Simple email validation
        String emailRegex = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";
        return email.matches(emailRegex);
    }

    /**
     * Generate default email subject
     */
    private String generateDefaultSubject(Payroll payroll, String employeeName) {
        return String.format("GODCosmetics | Bảng lương tháng %02d/%d - %s",
                payroll.getPayPeriodMonth(), payroll.getPayPeriodYear(), employeeName);
    }

    /**
     * Generate default email message
     */
    private String generateDefaultMessage(Payroll payroll, String employeeName) {
        return String.format(
                "Kính gửi %s,\n\n" +
                        "Đính kèm là phiếu lương của bạn tại GODCosmetics cho tháng %02d/%d.\n\n" +
                        "Tổng lương: %,.0f VNĐ\n" +
                        "Ngày thanh toán: %s\n\n" +
                        "Nếu có bất kỳ thắc mắc nào, vui lòng liên hệ %s.\n\n" +
                        "Trân trọng,\n" +
                        "%s",
                employeeName,
                payroll.getPayPeriodMonth(),
                payroll.getPayPeriodYear(),
                payroll.getNetPay(),
                payroll.getPayDate() != null ? payroll.getPayDate().format(DATE_FORMATTER) : "Chưa xác định",
                EMAIL_SIGNATURE,
                EMAIL_SIGNATURE);
    }

    /**
     * Send email với PDF attachment
     */
    private void sendEmailWithAttachment(String toEmail, String toName, String employeeCode,
            Payroll payroll, byte[] pdfBytes,
            String customSubject, String customMessage)
            throws Exception {

        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

        helper.setFrom(FROM_EMAIL, FROM_NAME);
        helper.setTo(toEmail);
        helper.setSubject(customSubject != null ? customSubject : generateDefaultSubject(payroll, toName));
        helper.setText(customMessage != null ? customMessage : generateDefaultMessage(payroll, toName));

        // Attach PDF
        String filename = String.format("Payslip_%s_%d_%d.pdf",
                employeeCode, payroll.getPayPeriodMonth(), payroll.getPayPeriodYear());
        helper.addAttachment(filename, new ByteArrayResource(pdfBytes));

        // Send email
        mailSender.send(message);
    }

    /**
     * Generate PDF payslip với iText
     */
    private byte[] generatePayslipPdf(Payroll payroll, String employeeName, String employeeCode,
            String departmentName, String positionTitle) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();

        PdfWriter writer = new PdfWriter(baos);
        PdfDocument pdfDoc = new PdfDocument(writer);
        Document document = new Document(pdfDoc);
        document.setFont(loadUnicodeFont(pdfDoc));

        // Title
        Paragraph brand = new Paragraph(BRAND_NAME)
                .setFontSize(14)
                .setBold()
                .setTextAlignment(TextAlignment.CENTER);
        document.add(brand);

        Paragraph title = new Paragraph("PHIẾU LƯƠNG NHÂN VIÊN")
                .setFontSize(20)
                .setBold()
                .setTextAlignment(TextAlignment.CENTER);
        document.add(title);

        Paragraph period = new Paragraph(String.format("Kỳ lương: %02d/%d   |   Ngày thanh toán: %s",
                payroll.getPayPeriodMonth(),
                payroll.getPayPeriodYear(),
                payroll.getPayDate() != null ? payroll.getPayDate().format(DATE_FORMATTER) : "Chưa xác định"))
                .setFontSize(11)
                .setTextAlignment(TextAlignment.CENTER)
                .setMarginBottom(15);
        document.add(period);

        // Employee Info table
        Table infoTable = new Table(UnitValue.createPercentArray(new float[] { 1, 1 }))
                .setWidth(UnitValue.createPercentValue(100))
                .setMarginBottom(15);
        infoTable.addCell(createPlainCell("Mã nhân viên").setBold());
        infoTable.addCell(createPlainCell(employeeCode));
        infoTable.addCell(createPlainCell("Họ và tên").setBold());
        infoTable.addCell(createPlainCell(employeeName));
        infoTable.addCell(createPlainCell("Phòng ban").setBold());
        infoTable.addCell(createPlainCell(
                departmentName != null && !departmentName.isEmpty() ? departmentName : "N/A"));
        infoTable.addCell(createPlainCell("Vị trí").setBold());
        infoTable.addCell(createPlainCell(
                positionTitle != null && !positionTitle.isEmpty() ? positionTitle : "N/A"));
        document.add(infoTable);

        // Salary Table
        Table table = new Table(UnitValue.createPercentArray(new float[] { 3, 2 }))
                .setWidth(UnitValue.createPercentValue(100));

        table.addHeaderCell(createHeaderCell("Khoản mục"));
        table.addHeaderCell(createHeaderCell("Số tiền (VNĐ)").setTextAlignment(TextAlignment.RIGHT));

        table.addCell(createPlainCell("Lương cơ bản"));
        table.addCell(createValueCell(payroll.getBaseSalary().doubleValue()));

        table.addCell(createPlainCell("Phụ cấp"));
        table.addCell(createValueCell(payroll.getTotalAllowances().doubleValue()));

        table.addCell(createPlainCell("Làm thêm giờ"));
        table.addCell(createValueCell(payroll.getOvertimePay().doubleValue()));

        table.addCell(createPlainCell("Tổng thu nhập"));
        table.addCell(createValueCell(payroll.getGrossPay().doubleValue()));

        table.addCell(createPlainCell("Khấu trừ"));
        table.addCell(createValueCell(payroll.getTotalDeductions().doubleValue()));

        Cell labelNet = createPlainCell("LƯƠNG THỰC NHẬN");
        labelNet.setBold();
        labelNet.setBackgroundColor(ColorConstants.LIGHT_GRAY);
        Cell valueNet = createValueCell(payroll.getNetPay().doubleValue());
        valueNet.setBold();
        valueNet.setBackgroundColor(ColorConstants.LIGHT_GRAY);
        table.addCell(labelNet);
        table.addCell(valueNet);

        document.add(table);

        document.add(new Paragraph("\nGhi chú: Vui lòng lưu trữ phiếu lương này để đối chiếu khi cần thiết.")
                .setFontSize(10));
        document.add(new Paragraph("Nếu có bất kỳ câu hỏi nào, vui lòng liên hệ bộ phận HR: hr@godcosmetics.com")
                .setFontSize(10));

        document.close();
        return baos.toByteArray();
    }

    private PdfFont loadUnicodeFont(PdfDocument pdfDoc) {
        try {
            String fontPath = WINDOWS_FONT_PATH != null ? WINDOWS_FONT_PATH : LINUX_FONT_PATH;
            return PdfFontFactory.createFont(fontPath, PdfEncodings.IDENTITY_H);
        } catch (Exception e) {
            try {
                // StandardFonts không hỗ trợ Unicode, nhưng vẫn dùng được cho fallback
                return PdfFontFactory.createFont(com.itextpdf.io.font.constants.StandardFonts.HELVETICA);
            } catch (Exception ex) {
                throw new RuntimeException("Unable to load PDF font", ex);
            }
        }
    }

    private Cell createHeaderCell(String text) {
        return new Cell()
                .add(new Paragraph(text).setBold())
                .setBackgroundColor(ColorConstants.BLACK)
                .setFontColor(ColorConstants.WHITE)
                .setTextAlignment(TextAlignment.CENTER)
                .setBorder(Border.NO_BORDER)
                .setBorderBottom(new SolidBorder(ColorConstants.GRAY, 0.5f))
                .setPadding(8);
    }

    private Cell createPlainCell(String text) {
        return new Cell()
                .add(new Paragraph(text))
                .setBorder(Border.NO_BORDER)
                .setBorderBottom(new SolidBorder(ColorConstants.LIGHT_GRAY, 0.3f))
                .setPadding(6);
    }

    private Cell createValueCell(double value) {
        return new Cell()
                .add(new Paragraph(String.format("%,.0f", value)))
                .setTextAlignment(TextAlignment.RIGHT)
                .setBorder(Border.NO_BORDER)
                .setBorderBottom(new SolidBorder(ColorConstants.LIGHT_GRAY, 0.3f))
                .setPadding(6);
    }
}
