package com.godteam.services.payrollservice.dto.email;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Request DTO để gửi email payslip hàng loạt
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SendBulkEmailRequest {

    /**
     * Danh sách payroll IDs cần gửi email
     */
    @NotEmpty(message = "Payroll IDs list cannot be empty")
    private List<Long> payrollIds;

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

