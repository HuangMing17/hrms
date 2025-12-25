package com.godteam.services.attendanceservice.dto.request;

import com.godteam.services.attendanceservice.enums.WorkScheduleStatus;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

@Data
public class UpdateWorkScheduleRequest {

    private Long workShiftId;

    private LocalDate scheduleDate;

    private WorkScheduleStatus status;

    @Size(max = 500, message = "Notes must not exceed 500 characters")
    private String notes;
}

