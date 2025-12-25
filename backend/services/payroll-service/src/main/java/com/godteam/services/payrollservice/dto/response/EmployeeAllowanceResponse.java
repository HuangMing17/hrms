package com.godteam.services.payrollservice.dto.response;

import com.godteam.services.payrollservice.enums.AllowanceType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * DTO cho response employee allowance
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmployeeAllowanceResponse {
    
    private Long id;
    private Long employeeId;
    private String employeeName;
    private String employeeCode;
    private Long allowanceId;
    private String allowanceName;
    private AllowanceType allowanceType;
    private BigDecimal allowanceAmount; // Số tiền mặc định từ allowance
    private BigDecimal customAmount; // Số tiền tùy chỉnh (nếu có)
    private BigDecimal actualAmount; // Số tiền thực tế (customAmount hoặc allowanceAmount)
    private LocalDate effectiveDate;
    private LocalDate endDate;
    private String notes;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

