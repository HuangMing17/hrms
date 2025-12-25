package com.godteam.services.leaveservice.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request DTO for approving/rejecting leave request
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApproveLeaveRequest {
    
    @NotNull(message = "Action is required")
    private String action; // APPROVE or REJECT
    
    @Size(max = 1000, message = "Comments must not exceed 1000 characters")
    private String comments;
}

