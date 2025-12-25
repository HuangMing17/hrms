package com.godteam.services.payrollservice.dto.email;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request DTO để gửi email payslip cho một payroll
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SendEmailRequest {

    /**
     * ID của payroll cần gửi email
     */
    @NotNull(message = "Payroll ID is required")
    private Long payrollId;

    /**
     * ID của user gửi email (admin/HR)
     */
    @NotNull(message = "Sender ID is required")
    private Long sentBy;

    /**
     * Custom email subject (optional)
     * Nếu null, sẽ dùng default subject
     */
    private String customSubject;

    /**
     * Custom email message (optional)
     * Nếu null, sẽ dùng default message
     */
    private String customMessage;
}

