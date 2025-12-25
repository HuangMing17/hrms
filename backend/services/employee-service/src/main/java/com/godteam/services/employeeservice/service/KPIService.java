package com.godteam.services.employeeservice.service;

import com.godteam.services.employeeservice.dto.response.KPIDataResponse;
import com.godteam.services.employeeservice.entity.Employee;
import com.godteam.services.employeeservice.exception.EmployeeNotFoundException;
import com.godteam.services.employeeservice.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

/**
 * Service xử lý KPI cho nhân viên
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KPIService {

    private final EmployeeRepository employeeRepository;

    // KPI Weights (có thể config trong application.yml)
    private static final BigDecimal SALES_WEIGHT = new BigDecimal("0.50"); // 50%
    private static final BigDecimal ATTENDANCE_WEIGHT = new BigDecimal("0.30"); // 30%
    private static final BigDecimal SATISFACTION_WEIGHT = new BigDecimal("0.20"); // 20%

    /**
     * Tính KPI cho nhân viên
     * Formula: KPI = (Sales Score * 50%) + (Attendance Score * 30%) + (Satisfaction Score * 20%)
     * 
     * @param employeeId ID của nhân viên
     * @return Điểm KPI tổng hợp
     */
    @Transactional
    public BigDecimal calculateKPI(Long employeeId) {
        log.info("Calculating KPI for employee: {}", employeeId);

        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new EmployeeNotFoundException("Employee not found with id: " + employeeId));

        if (employee.isDeleted()) {
            throw new RuntimeException("Cannot calculate KPI for deleted employee");
        }

        // Tính các chỉ số
        BigDecimal salesScore = calculateSalesScore(employee);
        BigDecimal attendanceScore = calculateAttendanceScore(employee);
        BigDecimal satisfactionScore = calculateSatisfactionScore(employee);

        // Tính KPI tổng hợp (weighted)
        BigDecimal kpi = salesScore.multiply(SALES_WEIGHT)
                .add(attendanceScore.multiply(ATTENDANCE_WEIGHT))
                .add(satisfactionScore.multiply(SATISFACTION_WEIGHT));

        // Làm tròn đến 2 chữ số thập phân
        kpi = kpi.setScale(2, RoundingMode.HALF_UP);

        // Cập nhật vào employee
        employee.setKpiRating(kpi);
        employee.setKpiUpdatedAt(LocalDateTime.now());
        employeeRepository.save(employee);

        log.info("KPI calculated for employee {}: {}", employeeId, kpi);
        return kpi;
    }

    /**
     * Tính điểm Sales (0-100)
     * Dựa trên % đạt mục tiêu doanh số
     */
    private BigDecimal calculateSalesScore(Employee employee) {
        if (employee.getSalesTarget() == null || 
            employee.getSalesTarget().compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.ZERO;
        }

        BigDecimal currentSales = employee.getCurrentSales() != null 
                ? employee.getCurrentSales() 
                : BigDecimal.ZERO;

        // Tính % đạt mục tiêu (có thể > 100% nếu vượt mục tiêu)
        BigDecimal achievement = currentSales
                .divide(employee.getSalesTarget(), 4, RoundingMode.HALF_UP)
                .multiply(new BigDecimal("100"));

        // Giới hạn tối đa 100 điểm (hoặc có thể cho phép > 100 nếu vượt mục tiêu)
        return achievement.min(new BigDecimal("100"));
    }

    /**
     * Tính điểm Attendance (0-100)
     * Dựa trên attendance rate (%)
     */
    private BigDecimal calculateAttendanceScore(Employee employee) {
        if (employee.getAttendanceRate() == null) {
            return BigDecimal.ZERO;
        }
        return employee.getAttendanceRate();
    }

    /**
     * Tính điểm Satisfaction (0-100)
     * Chuyển đổi từ scale 1-5 sang 0-100
     */
    private BigDecimal calculateSatisfactionScore(Employee employee) {
        if (employee.getCustomerSatisfactionScore() == null) {
            return BigDecimal.ZERO;
        }

        // Chuyển đổi từ 1-5 scale sang 0-100 scale
        // (score - 1) / (5 - 1) * 100
        BigDecimal score = employee.getCustomerSatisfactionScore();
        return score.subtract(BigDecimal.ONE)
                .divide(new BigDecimal("4"), 4, RoundingMode.HALF_UP)
                .multiply(new BigDecimal("100"));
    }

    /**
     * Cập nhật KPI cho nhân viên
     */
    @Transactional
    public KPIDataResponse updateKPI(Long employeeId, 
                                     BigDecimal salesTarget,
                                     BigDecimal currentSales,
                                     BigDecimal attendanceRate,
                                     BigDecimal customerSatisfactionScore) {
        log.info("Updating KPI for employee: {}", employeeId);

        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new EmployeeNotFoundException("Employee not found with id: " + employeeId));

        if (employee.isDeleted()) {
            throw new RuntimeException("Cannot update KPI for deleted employee");
        }

        // Cập nhật các giá trị
        if (salesTarget != null) {
            employee.setSalesTarget(salesTarget);
        }
        if (currentSales != null) {
            employee.setCurrentSales(currentSales);
        }
        if (attendanceRate != null) {
            employee.setAttendanceRate(attendanceRate);
        }
        if (customerSatisfactionScore != null) {
            employee.setCustomerSatisfactionScore(customerSatisfactionScore);
        }

        // Tự động tính lại KPI
        calculateKPI(employeeId);

        employee = employeeRepository.save(employee);

        // Build response
        BigDecimal salesAchievement = calculateSalesScore(employee);

        return KPIDataResponse.builder()
                .employeeId(employee.getId())
                .employeeName(employee.getFullName())
                .salesTarget(employee.getSalesTarget())
                .currentSales(employee.getCurrentSales())
                .salesAchievement(salesAchievement)
                .attendanceRate(employee.getAttendanceRate())
                .customerSatisfactionScore(employee.getCustomerSatisfactionScore())
                .kpiRating(employee.getKpiRating())
                .kpiUpdatedAt(employee.getKpiUpdatedAt())
                .build();
    }

    /**
     * Lấy KPI data của nhân viên
     */
    @Transactional(readOnly = true)
    public KPIDataResponse getKPIData(Long employeeId) {
        log.info("Getting KPI data for employee: {}", employeeId);

        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new EmployeeNotFoundException("Employee not found with id: " + employeeId));

        if (employee.isDeleted()) {
            throw new RuntimeException("Cannot get KPI for deleted employee");
        }

        BigDecimal salesAchievement = calculateSalesScore(employee);

        return KPIDataResponse.builder()
                .employeeId(employee.getId())
                .employeeName(employee.getFullName())
                .salesTarget(employee.getSalesTarget())
                .currentSales(employee.getCurrentSales())
                .salesAchievement(salesAchievement)
                .attendanceRate(employee.getAttendanceRate())
                .customerSatisfactionScore(employee.getCustomerSatisfactionScore())
                .kpiRating(employee.getKpiRating())
                .kpiUpdatedAt(employee.getKpiUpdatedAt())
                .build();
    }
}

