package com.godteam.services.attendanceservice.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Response DTO for attendance summary
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttendanceSummaryResponse {
    
    private Long employeeId;
    private String employeeName;
    private String employeeCode;
    private int year;
    private int month;
    private int totalDays;
    private int presentDays;
    private int lateDays;
    private int absentDays;
    private int halfDays;
    private long totalWorkHours; // in minutes
    private long totalOvertimeHours; // in minutes
}

