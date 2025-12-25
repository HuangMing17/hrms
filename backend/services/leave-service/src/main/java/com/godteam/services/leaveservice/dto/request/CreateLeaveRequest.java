package com.godteam.services.leaveservice.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Request DTO for creating leave request
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateLeaveRequest {
    
    @NotNull(message = "Leave type ID is required")
    private Long leaveTypeId;
    
    @NotNull(message = "Start date is required")
    private LocalDate startDate;
    
    @NotNull(message = "End date is required")
    private LocalDate endDate;
    
    @Size(max = 1000, message = "Reason must not exceed 1000 characters")
    private String reason;
}

