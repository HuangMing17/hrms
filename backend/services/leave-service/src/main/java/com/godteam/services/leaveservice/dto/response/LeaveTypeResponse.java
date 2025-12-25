package com.godteam.services.leaveservice.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Response DTO for leave type
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LeaveTypeResponse {
    
    private Long id;
    private String name;
    private String code;
    private String description;
    private Integer maxDaysPerYear;
    private Boolean requiresApproval;
    private Boolean isPaid;
    private Boolean carryForward;
    private Boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

