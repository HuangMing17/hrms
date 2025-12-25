package com.godteam.services.departmentservice.dto.response;

import com.godteam.services.departmentservice.enums.PositionLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO cho response thông tin position
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PositionResponse {

    private Long id;
    private String title;
    private String code;
    private String description;
    private PositionLevel level;
    private BigDecimal baseSalary;
    private Long departmentId;
    private Boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

