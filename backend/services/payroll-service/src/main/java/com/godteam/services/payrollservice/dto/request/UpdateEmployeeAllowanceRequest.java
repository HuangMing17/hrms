package com.godteam.services.payrollservice.dto.request;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * DTO cho request cập nhật phụ cấp của nhân viên
 */
@Data
public class UpdateEmployeeAllowanceRequest {
    
    /**
     * Số tiền phụ cấp tùy chỉnh (nếu null thì dùng allowance.amount)
     */
    private BigDecimal customAmount;
    
    /**
     * Ngày hiệu lực
     */
    private LocalDate effectiveDate;
    
    /**
     * Ngày kết thúc (null = vô thời hạn)
     */
    private LocalDate endDate;
    
    /**
     * Ghi chú
     */
    private String notes;
}

