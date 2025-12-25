package com.godteam.services.payrollservice.entity;

import com.godteam.services.payrollservice.dto.response.DeductionDetail;
import com.godteam.services.payrollservice.entity.converter.DeductionDetailListConverter;
import com.godteam.services.payrollservice.enums.PayrollStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Entity đại diện cho payroll
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Entity
@Table(name = "payrolls")
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Payroll extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // External service ID
    @Column(name = "employee_id", nullable = false)
    private Long employeeId;

    @Column(name = "pay_period_month", nullable = false)
    private Integer payPeriodMonth;

    @Column(name = "pay_period_year", nullable = false)
    private Integer payPeriodYear;

    @Column(name = "pay_period_start", nullable = false)
    private LocalDate payPeriodStart;

    @Column(name = "pay_period_end")
    private LocalDate payPeriodEnd;

    @Column(name = "pay_date", nullable = false)
    private LocalDate payDate;

    @Column(name = "base_salary", precision = 15, scale = 2, nullable = false)
    private BigDecimal baseSalary;

    @Column(name = "total_allowances", precision = 15, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal totalAllowances = BigDecimal.ZERO;

    @Column(name = "total_deductions", precision = 15, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal totalDeductions = BigDecimal.ZERO;

    @Column(name = "overtime_pay", precision = 15, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal overtimePay = BigDecimal.ZERO;

    @Column(name = "gross_pay", precision = 15, scale = 2, nullable = false)
    private BigDecimal grossPay;

    @Column(name = "net_pay", precision = 15, scale = 2, nullable = false)
    private BigDecimal netPay;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private PayrollStatus status = PayrollStatus.DRAFT;

    @Column(name = "payslip_path", length = 500)
    private String payslipPath;

    @Column(name = "processed_at")
    private LocalDateTime processedAt;

    /**
     * Chi tiết từng khoản khấu trừ (lưu dưới dạng JSON)
     * Ví dụ: [{"name": "Tiền thuê", "amount": 100000}, {"name": "Phạt đi trễ", "amount": 200000}]
     */
    @Column(name = "deduction_details", columnDefinition = "TEXT")
    @Convert(converter = DeductionDetailListConverter.class)
    @Builder.Default
    private List<DeductionDetail> deductionDetails = new ArrayList<>();

    @PrePersist
    @PreUpdate
    protected void calculateGrossAndNetPay() {
        if (baseSalary != null) {
            grossPay = baseSalary.add(totalAllowances).add(overtimePay);
            netPay = grossPay.subtract(totalDeductions);
        }
    }
}

