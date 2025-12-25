package com.godteam.services.payrollservice.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Entity để lưu lịch sử gửi email payslip
 * Tracking: PENDING -> SENT/FAILED
 */
@Entity
@Table(name = "payroll_email_logs")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PayrollEmailLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * ID của payroll record
     */
    @Column(name = "payroll_id", nullable = false)
    private Long payrollId;

    /**
     * ID của employee nhận email
     */
    @Column(name = "employee_id", nullable = false)
    private Long employeeId;

    /**
     * Email address của employee
     */
    @Column(name = "recipient_email", nullable = false)
    private String recipientEmail;

    /**
     * Tên employee (for display)
     */
    @Column(name = "employee_name")
    private String employeeName;

    /**
     * Email subject
     */
    @Column(name = "subject")
    private String subject;

    /**
     * Status: PENDING, SENT, FAILED
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private EmailStatus status;

    /**
     * Error message nếu gửi failed
     */
    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    /**
     * Số lần retry (nếu có)
     */
    @Column(name = "retry_count")
    @Builder.Default
    private Integer retryCount = 0;

    /**
     * Thời gian tạo log
     */
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * Thời gian gửi thành công hoặc failed
     */
    @Column(name = "sent_at")
    private LocalDateTime sentAt;

    /**
     * User ID của người trigger gửi email (admin/HR)
     */
    @Column(name = "sent_by")
    private Long sentBy;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (status == null) {
            status = EmailStatus.PENDING;
        }
    }

    /**
     * Email Status Enum
     */
    public enum EmailStatus {
        PENDING,   // Đang chờ gửi
        SENT,      // Đã gửi thành công
        FAILED     // Gửi thất bại
    }
}

