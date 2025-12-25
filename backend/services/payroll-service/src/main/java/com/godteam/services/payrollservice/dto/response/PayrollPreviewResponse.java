package com.godteam.services.payrollservice.dto.response;

import com.godteam.services.payrollservice.enums.PayrollStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * DTO dùng cho lương tạm tính (preview / running salary)
 * Không gắn với bản ghi Payroll trong DB.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PayrollPreviewResponse {

    private Long employeeId;
    private String employeeCode;
    private String employeeName;
    private String positionTitle; // Chức vụ
    private String departmentName; // Tên phòng ban
    private Integer payPeriodMonth;
    private Integer payPeriodYear;

    private BigDecimal baseSalary;
    private BigDecimal totalAllowances;
    private BigDecimal totalDeductions;
    private BigDecimal overtimePay;
    private BigDecimal grossPay;
    private BigDecimal netPay;
    
    // Thông tin chấm công
    private Integer actualWorkingDays; // Ngày công thực tế
    private Integer presentDays; // Số ngày có mặt
    private BigDecimal actualSalary; // Lương thực tế (baseSalary * actualWorkingDays / standardDays)
    
    // Chi tiết phụ cấp
    private BigDecimal lunchAllowance; // Phụ cấp ăn trưa
    private BigDecimal phoneAllowance; // Phụ cấp điện thoại
    private BigDecimal responsibilityAllowance; // Phụ cấp trách nhiệm

    /**
     * Trạng thái mô phỏng, luôn là DRAFT để FE dễ hiển thị.
     */
    @Builder.Default
    private PayrollStatus status = PayrollStatus.DRAFT;
    
    /**
     * Chi tiết từng khoản khấu trừ
     */
    @Builder.Default
    private List<DeductionDetail> deductionDetails = new ArrayList<>();
}



