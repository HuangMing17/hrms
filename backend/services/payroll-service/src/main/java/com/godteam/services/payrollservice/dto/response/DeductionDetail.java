package com.godteam.services.payrollservice.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * DTO mô tả chi tiết từng khoản khấu trừ trong bảng lương
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeductionDetail {
    
    /**
     * Tên khoản khấu trừ (ví dụ: "Tiền thuê", "Phạt đi trễ", "Thuế TNCN", "BHXH")
     */
    private String name;
    
    /**
     * Mô tả chi tiết (ví dụ: "Tiền thuê tháng 11", "Đi trễ 2 lần")
     */
    private String description;
    
    /**
     * Số tiền khấu trừ
     */
    private BigDecimal amount;
    
    /**
     * Loại khấu trừ (FIXED, PERCENTAGE, VARIABLE)
     */
    private String type;
    
    /**
     * Có bắt buộc không
     */
    private Boolean mandatory;
}



