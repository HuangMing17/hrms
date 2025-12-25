package com.godteam.services.payrollservice.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * Response DTO for payroll summary
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PayrollSummaryResponse {
    
    private Integer payPeriodMonth;
    private Integer payPeriodYear;
    private Integer totalEmployees;
    private BigDecimal totalBaseSalary;
    private BigDecimal totalOvertimePay;
    private BigDecimal totalAllowances;
    private BigDecimal totalDeductions;
    private BigDecimal totalGrossPay;
    private BigDecimal totalNetPay;
    private List<PayrollResponse> payrolls;
    
    /**
     * Flag để phân biệt giữa payrolls thật và preview
     * true = đây là dữ liệu preview (tạm tính)
     * false = đây là payrolls thật đã được tính và lưu trong DB
     */
    @Builder.Default
    private Boolean isPreview = false;
}

