package com.godteam.services.payrollservice.dto.request;

import com.godteam.services.payrollservice.enums.AllowanceType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;

/**
 * DTO cho request tạo allowance
 */
@Data
public class CreateAllowanceRequest {
    
    @NotBlank(message = "Tên phụ cấp không được để trống")
    private String name;
    
    private String description;
    
    @NotNull(message = "Loại phụ cấp không được để trống")
    private AllowanceType type;
    
    @NotNull(message = "Mức phụ cấp không được để trống")
    @Positive(message = "Mức phụ cấp phải lớn hơn 0")
    private BigDecimal amount;
    
    private Boolean taxable = true;
    
    private Boolean active = true;
}


