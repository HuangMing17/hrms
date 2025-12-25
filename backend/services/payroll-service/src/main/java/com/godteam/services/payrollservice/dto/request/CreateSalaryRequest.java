package com.godteam.services.payrollservice.dto.request;

import com.godteam.services.payrollservice.enums.PayFrequency;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Request DTO for creating a new salary record
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateSalaryRequest {
    
    @NotNull(message = "Base salary is required")
    @DecimalMin(value = "0.01", message = "Base salary must be greater than 0")
    private BigDecimal baseSalary;
    
    @NotNull(message = "Gross salary is required")
    @DecimalMin(value = "0.01", message = "Gross salary must be greater than 0")
    private BigDecimal grossSalary;
    
    @Builder.Default
    private String currency = "VND";
    
    @NotNull(message = "Pay frequency is required")
    private PayFrequency payFrequency;
    
    @NotNull(message = "Effective date is required")
    private LocalDate effectiveDate;
    
    private LocalDate endDate;
    
    @Builder.Default
    private Boolean active = true;
}

