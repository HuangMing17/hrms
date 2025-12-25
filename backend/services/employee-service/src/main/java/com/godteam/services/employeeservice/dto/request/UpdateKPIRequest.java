package com.godteam.services.employeeservice.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * DTO cho request cập nhật KPI
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateKPIRequest {

    @NotNull(message = "Sales target is required")
    @DecimalMin(value = "0.0", message = "Sales target must be >= 0")
    private BigDecimal salesTarget; // Mục tiêu doanh số tháng

    private BigDecimal currentSales; // Doanh số hiện tại (có thể null)

    @DecimalMin(value = "0.0", message = "Attendance rate must be >= 0")
    @DecimalMax(value = "100.0", message = "Attendance rate must be <= 100")
    private BigDecimal attendanceRate; // Tỷ lệ chấm công (%)

    @DecimalMin(value = "1.0", message = "Customer satisfaction must be >= 1")
    @DecimalMax(value = "5.0", message = "Customer satisfaction must be <= 5")
    private BigDecimal customerSatisfactionScore; // Điểm hài lòng khách hàng (1-5)
}

