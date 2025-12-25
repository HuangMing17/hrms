package com.godteam.services.employeeservice.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO cho response KPI data
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class KPIDataResponse {
    private Long employeeId;
    private String employeeName;
    private BigDecimal salesTarget;
    private BigDecimal currentSales;
    private BigDecimal salesAchievement; // % đạt mục tiêu
    private BigDecimal attendanceRate;
    private BigDecimal customerSatisfactionScore;
    private BigDecimal kpiRating; // Điểm KPI tổng hợp
    private LocalDateTime kpiUpdatedAt;
}

