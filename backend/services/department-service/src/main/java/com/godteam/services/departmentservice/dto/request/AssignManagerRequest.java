package com.godteam.services.departmentservice.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO cho request gán trưởng phòng
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AssignManagerRequest {

    @NotNull(message = "Manager ID is required")
    private Long managerId;
}

