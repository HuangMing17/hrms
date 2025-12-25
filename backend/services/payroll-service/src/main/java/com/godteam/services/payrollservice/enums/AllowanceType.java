package com.godteam.services.payrollservice.enums;

/**
 * Loại phụ cấp
 * - FIXED: Phụ cấp cố định (số tiền cố định mỗi tháng)
 * - PERCENTAGE: Phụ cấp theo phần trăm (tính theo % lương cơ bản)
 * - VARIABLE: Phụ cấp biến động (số tiền có thể thay đổi theo từng tháng)
 */
public enum AllowanceType {
    FIXED,      // Phụ cấp cố định
    PERCENTAGE, // Phụ cấp phần trăm
    VARIABLE    // Phụ cấp biến động
}

