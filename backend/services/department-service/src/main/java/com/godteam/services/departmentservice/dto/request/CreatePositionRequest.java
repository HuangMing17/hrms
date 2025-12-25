package com.godteam.services.departmentservice.dto.request;

import com.godteam.services.departmentservice.enums.PositionLevel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * DTO cho request tạo position mới
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreatePositionRequest {

    @NotBlank(message = "Position title is required")
    @Size(max = 100, message = "Position title must not exceed 100 characters")
    private String title;

    @NotBlank(message = "Position code is required")
    @Size(max = 20, message = "Position code must not exceed 20 characters")
    private String code;

    @Size(max = 500, message = "Description must not exceed 500 characters")
    private String description;

    @NotNull(message = "Position level is required")
    private PositionLevel level;

    private BigDecimal baseSalary;

    private Long departmentId;

    @Builder.Default
    private Boolean active = true;
}

