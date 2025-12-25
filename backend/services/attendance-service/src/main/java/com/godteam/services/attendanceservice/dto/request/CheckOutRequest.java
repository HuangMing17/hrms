package com.godteam.services.attendanceservice.dto.request;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request DTO for check-out
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CheckOutRequest {
    
    @Size(max = 500, message = "Notes must not exceed 500 characters")
    private String notes;
    
    private String location;
}

