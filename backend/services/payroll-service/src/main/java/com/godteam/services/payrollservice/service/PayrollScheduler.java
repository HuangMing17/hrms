package com.godteam.services.payrollservice.service;

import com.godteam.services.payrollservice.dto.request.CalculatePayrollRequest;
import com.godteam.services.payrollservice.entity.Salary;
import com.godteam.services.payrollservice.repository.SalaryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Scheduler tự động tổng kết lương vào cuối tháng.
 * Sử dụng lại luồng calculatePayroll hiện tại.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PayrollScheduler {

    private final PayrollService payrollService;
    private final SalaryRepository salaryRepository;

    /**
     * Chạy lúc 01:00 sáng ngày cuối cùng của mỗi tháng.
     * Cron "0 0 1 L * ?" = giây, phút, giờ, ngày-cuối-tháng, tháng, thứ
     */
    @Scheduled(cron = "0 0 1 L * ?")
    public void autoCalculateMonthlyPayroll() {
        LocalDate today = LocalDate.now();
        int month = today.getMonthValue();
        int year = today.getYear();

        log.info("Scheduled monthly payroll calculation triggered for period: {}/{}", month, year);

        // Lấy các salary đang hiệu lực tại ngày cuối tháng → danh sách nhân viên cần tính lương
        List<Salary> activeSalaries = salaryRepository.findActiveSalariesByDate(today);
        List<Long> employeeIds = activeSalaries.stream()
                .map(Salary::getEmployeeId)
                .distinct()
                .collect(Collectors.toList());

        if (employeeIds.isEmpty()) {
            log.warn("No active salaries found for scheduled payroll calculation at period: {}/{}", month, year);
            return;
        }

        try {
            CalculatePayrollRequest request = CalculatePayrollRequest.builder()
                    .payPeriodMonth(month)
                    .payPeriodYear(year)
                    .employeeIds(employeeIds)
                    .includeAllowances(true)
                    .includeDeductions(true)
                    .includeOvertime(true)
                    .build();

            payrollService.calculatePayroll(request);
            log.info("Scheduled monthly payroll calculation completed for {} employees (period: {}/{})",
                    employeeIds.size(), month, year);
        } catch (Exception ex) {
            log.error("Error during scheduled monthly payroll calculation for period {}/{}: {}",
                    month, year, ex.getMessage(), ex);
        }
    }
}



