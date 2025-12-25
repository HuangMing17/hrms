package com.godteam.services.payrollservice.dto.email;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Result DTO cho một email send operation
 * Dùng để track success/failure của từng email
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmailSendResult {

    /**
     * Payroll ID
     */
    private Long payrollId;

    /**
     * Employee ID
     */
    private Long employeeId;

    /**
     * Employee name
     */
    private String employeeName;

    /**
     * Email address
     */
    private String email;

    /**
     * Success status
     */
    private boolean success;

    /**
     * Error message nếu failed
     */
    private String errorMessage;

    /**
     * Email log ID (nếu đã lưu vào database)
     */
    private Long emailLogId;
}

