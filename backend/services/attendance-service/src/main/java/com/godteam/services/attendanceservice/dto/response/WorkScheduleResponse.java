package com.godteam.services.attendanceservice.dto.response;

import com.godteam.services.attendanceservice.enums.WorkScheduleStatus;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
public class WorkScheduleResponse {
    private Long id;
    private Long employeeId;
    private String employeeCode;
    private String employeeName;
    private Long departmentId;
    private String departmentName;
    private Long workShiftId;
    private String workShiftName;
    private LocalDate scheduleDate;
    private WorkScheduleStatus status;
    private String notes;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

