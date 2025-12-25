package com.godteam.services.payrollservice.dto.response;

import com.godteam.services.payrollservice.enums.PayFrequency;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Response DTO for salary information
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SalaryResponse {
    
    private Long id;
    private Long employeeId;
    private String employeeName;
    private String employeeCode;
    private BigDecimal baseSalary;
    private BigDecimal grossSalary;
    private String currency;
    private PayFrequency payFrequency;
    private LocalDate effectiveDate;
    private LocalDate endDate;
    private Boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

