package com.godteam.services.attendanceservice.dto.request;

import com.godteam.services.attendanceservice.enums.WorkScheduleStatus;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

@Data
public class CreateWorkScheduleRequest {

    @NotNull(message = "Employee ID is required")
    private Long employeeId;

    @NotNull(message = "Work shift ID is required")
    private Long workShiftId;

    @NotNull(message = "Schedule date is required")
    @FutureOrPresent(message = "Schedule date must be today or in the future")
    private LocalDate scheduleDate;

    private WorkScheduleStatus status = WorkScheduleStatus.SCHEDULED;

    @Size(max = 500, message = "Notes must not exceed 500 characters")
    private String notes;
}

