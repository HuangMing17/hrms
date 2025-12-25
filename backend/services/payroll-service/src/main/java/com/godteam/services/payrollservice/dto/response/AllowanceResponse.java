package com.godteam.services.payrollservice.dto.response;

import com.godteam.services.payrollservice.enums.AllowanceType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO cho response allowance
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AllowanceResponse {
    
    private Long id;
    private String name;
    private String description;
    private AllowanceType type;
    private BigDecimal amount;
    private Boolean taxable;
    private Boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}


