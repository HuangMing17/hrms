package com.godteam.services.payrollservice.dto.response;

import com.godteam.services.payrollservice.enums.PayrollStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Response DTO for payroll information
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PayrollResponse {
    
    private Long id;
    private Long employeeId;
    private String employeeName;
    private String employeeCode;
    /**
     * Thông tin chức vụ/phòng ban để phục vụ báo cáo chi tiết (department report, AI report)
     * Các field này có thể null nếu không batch-load từ employee-service.
     */
    private String positionTitle;
    private String departmentName;
    private Integer payPeriodMonth;
    private Integer payPeriodYear;
    private LocalDate payDate;
    private BigDecimal baseSalary;
    private BigDecimal totalAllowances;
    private BigDecimal totalDeductions;
    private BigDecimal overtimePay;
    private BigDecimal grossPay;
    private BigDecimal netPay;
    private PayrollStatus status;
    private String payslipPath;
    private LocalDateTime processedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    
    /**
     * Chi tiết từng khoản khấu trừ
     */
    @Builder.Default
    private List<DeductionDetail> deductionDetails = new ArrayList<>();

    /**
     * Các field mở rộng dùng cho báo cáo (không nhất thiết được lưu trong bảng payroll)
     * - Được tính toán động từ Attendance Service / Allowance Service khi cần.
     */
    // Thông tin chấm công
    private Integer actualWorkingDays; // Ngày công thực tế
    private Integer presentDays;       // Số ngày có mặt
    private BigDecimal actualSalary;   // Lương thực tế (baseSalary * actualWorkingDays / standardDays)

    // Chi tiết phụ cấp (nếu cần hiển thị chi tiết, ngoài totalAllowances)
    private BigDecimal lunchAllowance;          // Phụ cấp ăn trưa
    private BigDecimal phoneAllowance;          // Phụ cấp điện thoại
    private BigDecimal responsibilityAllowance; // Phụ cấp trách nhiệm
}

