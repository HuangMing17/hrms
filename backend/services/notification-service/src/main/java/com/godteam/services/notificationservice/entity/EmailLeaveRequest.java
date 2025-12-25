package com.godteam.services.notificationservice.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Entity to track email leave requests processing
 */
@Entity
@Table(name = "email_leave_requests")
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmailLeaveRequest extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "email_message_id", unique = true, nullable = false, length = 255)
    private String emailMessageId;

    @Column(name = "sender_email", nullable = false, length = 255)
    private String senderEmail;

    @Column(name = "email_subject", columnDefinition = "TEXT")
    private String emailSubject;

    @Column(name = "email_content", nullable = false, columnDefinition = "TEXT")
    private String emailContent;

    @Column(name = "employee_id")
    private Long employeeId;

    @Column(name = "leave_request_id")
    private Long leaveRequestId;

    @Column(name = "parsed_data", columnDefinition = "TEXT")
    private String parsedData; // JSON string of LeaveRequestParseResult

    @Column(name = "confidence")
    private Double confidence;

    @Column(name = "status", nullable = false, length = 50)
    @Builder.Default
    private String status = "PENDING"; // PENDING, PROCESSED, FAILED, NEEDS_REVIEW, MISSING_INFO

    @Column(name = "missing_fields", columnDefinition = "TEXT[]")
    private String[] missingFields; // Array of missing field names

    @Column(name = "response_email_sent")
    @Builder.Default
    private Boolean responseEmailSent = false;

    @Column(name = "response_sent_at")
    private LocalDateTime responseSentAt;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "processed_at")
    private LocalDateTime processedAt;
}
