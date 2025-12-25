package com.godteam.services.attendanceservice.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.time.LocalTime;
import java.time.LocalDateTime;

/**
 * Response DTO for work shift information
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkShiftResponse {
    
    private Long id;
    private String name;
    private LocalTime startTime;
    private LocalTime endTime;
    private Duration breakDuration;
    private Boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

