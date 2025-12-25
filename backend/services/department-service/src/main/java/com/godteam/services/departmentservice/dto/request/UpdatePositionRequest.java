package com.godteam.services.departmentservice.dto.request;

import com.godteam.services.departmentservice.enums.PositionLevel;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * DTO cho request cập nhật position
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdatePositionRequest {

    @Size(max = 100, message = "Position title must not exceed 100 characters")
    private String title;

    @Size(max = 500, message = "Description must not exceed 500 characters")
    private String description;

    private PositionLevel level;

    private BigDecimal baseSalary;

    private Long departmentId;

    private Boolean active;
}

