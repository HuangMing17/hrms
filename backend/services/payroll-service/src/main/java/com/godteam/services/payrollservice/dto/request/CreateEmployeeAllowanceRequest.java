package com.godteam.services.payrollservice.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * DTO cho request gán phụ cấp cho nhân viên
 */
@Data
public class CreateEmployeeAllowanceRequest {
    
    @NotNull(message = "ID nhân viên không được để trống")
    @Positive(message = "ID nhân viên phải lớn hơn 0")
    private Long employeeId;
    
    @NotNull(message = "ID loại phụ cấp không được để trống")
    @Positive(message = "ID loại phụ cấp phải lớn hơn 0")
    private Long allowanceId;
    
    /**
     * Số tiền phụ cấp tùy chỉnh (nếu null thì dùng allowance.amount)
     */
    private BigDecimal customAmount;
    
    @NotNull(message = "Ngày hiệu lực không được để trống")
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


