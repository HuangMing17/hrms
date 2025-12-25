package com.godteam.services.payrollservice.dto.request;

import com.godteam.services.payrollservice.enums.PayFrequency;
import jakarta.validation.constraints.DecimalMin;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Request DTO for updating an existing salary record
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateSalaryRequest {
    
    @DecimalMin(value = "0.01", message = "Base salary must be greater than 0")
    private BigDecimal baseSalary;
    
    @DecimalMin(value = "0.01", message = "Gross salary must be greater than 0")
    private BigDecimal grossSalary;
    
    private String currency;
    
    private PayFrequency payFrequency;
    
    private LocalDate effectiveDate;
    
    private LocalDate endDate;
    
    private Boolean active;
}

