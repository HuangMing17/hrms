package com.godteam.services.notificationservice.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * DTO for AI parsing result of leave request email
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LeaveRequestParseResult {

    /**
     * Whether the email is a leave request
     */
    private Boolean isLeaveRequest;

    /**
     * Employee name extracted from email (if mentioned)
     */
    private String employeeName;

    /**
     * Start date of leave (YYYY-MM-DD format)
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate startDate;

    /**
     * End date of leave (YYYY-MM-DD format)
     */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate endDate;

    /**
     * Reason for leave
     */
    private String reason;

    /**
     * Leave type (e.g., "Annual Leave", "Sick Leave")
     */
    private String leaveType;

    /**
     * AI confidence score (0.0 - 1.0)
     */
    private Double confidence;

    /**
     * Get list of missing required fields
     */
    public List<String> getMissingFields() {
        List<String> missing = new ArrayList<>();

        if (startDate == null) {
            missing.add("Ngày bắt đầu nghỉ");
        }
        if (endDate == null) {
            missing.add("Ngày kết thúc nghỉ");
        }
        if (reason == null || reason.trim().isEmpty()) {
            missing.add("Lý do nghỉ phép");
        }

        return missing;
    }

    /**
     * Check if required fields are missing
     */
    public boolean hasMissingRequiredFields() {
        return startDate == null || endDate == null;
    }

    /**
     * Check if confidence is too low
     */
    public boolean isLowConfidence() {
        return confidence == null || confidence < 0.7;
    }
}

