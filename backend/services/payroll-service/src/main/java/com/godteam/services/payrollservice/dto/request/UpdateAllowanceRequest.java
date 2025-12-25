package com.godteam.services.payrollservice.dto.request;

import com.godteam.services.payrollservice.enums.AllowanceType;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;

/**
 * DTO cho request cập nhật allowance
 */
@Data
public class UpdateAllowanceRequest {
    
    private String name;
    
    private String description;
    
    private AllowanceType type;
    
    @Positive(message = "Mức phụ cấp phải lớn hơn 0")
    private BigDecimal amount;
    
    private Boolean taxable;
    
    private Boolean active;
}

