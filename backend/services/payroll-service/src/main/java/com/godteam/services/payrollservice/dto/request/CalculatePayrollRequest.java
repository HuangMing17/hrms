package com.godteam.services.payrollservice.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Request DTO for calculating payroll
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CalculatePayrollRequest {

    @NotNull(message = "Pay period month is required")
    @Min(value = 1, message = "Month must be between 1 and 12")
    @Max(value = 12, message = "Month must be between 1 and 12")
    private Integer payPeriodMonth;

    @NotNull(message = "Pay period year is required")
    @Min(value = 2000, message = "Year must be 2000 or later")
    @Max(value = 2100, message = "Year must be 2100 or earlier")
    private Integer payPeriodYear;
    
    private List<Long> employeeIds;
    
    private Long departmentId;
    
    @Builder.Default
    private Boolean includeOvertime = true;
    
    @Builder.Default
    private Boolean includeAllowances = true;
    
    @Builder.Default
    private Boolean includeDeductions = true;
}

