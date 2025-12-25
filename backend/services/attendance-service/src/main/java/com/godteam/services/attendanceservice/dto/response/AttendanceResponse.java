package com.godteam.services.attendanceservice.dto.response;

import com.godteam.services.attendanceservice.enums.AttendanceStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Response DTO for attendance information
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttendanceResponse {
    
    private Long id;
    private Long employeeId;
    private String employeeName;
    private String employeeCode;
    private String positionTitle; // Chức vụ
    private String departmentName; // Tên phòng ban
    private LocalDate attendanceDate;
    private LocalTime checkInTime;
    private LocalTime checkOutTime;
    private AttendanceStatus status;
    private Duration workHours;
    private Duration overtimeHours;
    private String notes;
    private Long workShiftId;
    private String workShiftName;
}

