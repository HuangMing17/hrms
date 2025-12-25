package com.godteam.services.payrollservice.scheduler;

import com.godteam.services.payrollservice.entity.Salary;
import com.godteam.services.payrollservice.repository.SalaryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * Scheduler tự động kích hoạt và deactivate salary dựa trên effectiveDate và endDate
 * Chạy mỗi ngày để đảm bảo salary được kích hoạt đúng thời điểm
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SalaryActivationScheduler {

    private final SalaryRepository salaryRepository;

    /**
     * Chạy mỗi ngày lúc 00:01 để kích hoạt/deactivate salary
     * Cron: "0 1 0 * * ?" = giây, phút, giờ, ngày, tháng, thứ
     */
    @Scheduled(cron = "0 1 0 * * ?")
    @Transactional
    public void activateSalariesForToday() {
        LocalDate today = LocalDate.now();
        log.info("Salary activation scheduler triggered for date: {}", today);

        // 1. Kích hoạt salary mới có effectiveDate = today và đang inactive
        List<Salary> salariesToActivate = salaryRepository.findByEffectiveDateAndActiveFalse(today);
        int activatedCount = 0;
        for (Salary salary : salariesToActivate) {
            if (!salary.getDeleted()) {
                salary.setActive(true);
                salaryRepository.save(salary);
                activatedCount++;
                log.info("Activated salary {} for employee {} (effectiveDate: {})",
                        salary.getId(), salary.getEmployeeId(), today);
            }
        }

        // 2. Deactivate salary cũ có endDate = yesterday và đang active
        LocalDate yesterday = today.minusDays(1);
        List<Salary> salariesToDeactivate = salaryRepository.findByEndDateAndActiveTrue(yesterday);
        int deactivatedCount = 0;
        for (Salary salary : salariesToDeactivate) {
            if (!salary.getDeleted()) {
                salary.setActive(false);
                salaryRepository.save(salary);
                deactivatedCount++;
                log.info("Deactivated salary {} for employee {} (endDate: {})",
                        salary.getId(), salary.getEmployeeId(), yesterday);
            }
        }

        if (activatedCount > 0 || deactivatedCount > 0) {
            log.info("Salary activation scheduler completed: {} activated, {} deactivated",
                    activatedCount, deactivatedCount);
        } else {
            log.debug("No salary status changes needed for date: {}", today);
        }
    }
}



