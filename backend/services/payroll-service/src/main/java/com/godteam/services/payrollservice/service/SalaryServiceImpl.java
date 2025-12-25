package com.godteam.services.payrollservice.service;

import com.godteam.services.payrollservice.client.EmployeeServiceClient;
import com.godteam.services.payrollservice.dto.request.CreateSalaryRequest;
import com.godteam.services.payrollservice.dto.request.UpdateSalaryRequest;
import com.godteam.services.payrollservice.dto.response.SalaryResponse;
import com.godteam.services.payrollservice.entity.Salary;
import com.godteam.services.payrollservice.exception.SalaryNotFoundException;
import com.godteam.services.payrollservice.repository.SalaryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Service implementation cho Salary Management
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SalaryServiceImpl implements SalaryService {

    private final SalaryRepository salaryRepository;
    private final EmployeeServiceClient employeeServiceClient;

    @Override
    @Transactional(readOnly = true)
    public SalaryResponse getCurrentSalaryByEmployee(Long employeeId) {
        Salary salary = salaryRepository.findCurrentSalaryByEmployee(employeeId)
                .orElseThrow(() -> new SalaryNotFoundException("No active salary found for employee: " + employeeId));

        return mapToResponse(salary);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SalaryResponse> getSalaryHistoryByEmployee(Long employeeId) {
        return salaryRepository.findByEmployeeId(employeeId).stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public SalaryResponse createSalary(Long employeeId, CreateSalaryRequest request) {
        log.info("Creating new salary for employee: {}", employeeId);

        // Validate effective date is not before today (allow today and future dates)
        LocalDate today = LocalDate.now();
        if (request.getEffectiveDate().isBefore(today)) {
            throw new IllegalArgumentException("Effective date cannot be before today");
        }

        // Validate grossSalary >= baseSalary
        if (request.getGrossSalary().compareTo(request.getBaseSalary()) < 0) {
            throw new IllegalArgumentException("Gross salary must be greater than or equal to base salary");
        }

        // Deactivate current active salary if exists
        Optional<Salary> currentSalary = salaryRepository.findCurrentSalaryByEmployee(employeeId);
        if (currentSalary.isPresent()) {
            Salary oldSalary = currentSalary.get();
            oldSalary.setActive(false);
            // Nếu effectiveDate trong tương lai, set endDate = effectiveDate - 1
            // Nếu effectiveDate = today, set endDate = today - 1
            LocalDate oldEndDate = request.getEffectiveDate().isAfter(today) 
                    ? request.getEffectiveDate().minusDays(1) 
                    : today.minusDays(1);
            oldSalary.setEndDate(oldEndDate);
            salaryRepository.save(oldSalary);
            log.info("Deactivated previous salary: {} with endDate: {}", oldSalary.getId(), oldEndDate);
        }

        // Xác định active status: nếu effectiveDate trong tương lai → active = false
        // Scheduler sẽ tự động kích hoạt khi đến effectiveDate
        Boolean shouldBeActive = request.getActive() != null ? request.getActive() : true;
        if (request.getEffectiveDate().isAfter(today)) {
            shouldBeActive = false;
            log.info("Salary will be created as inactive (effectiveDate: {} is in the future). Will be activated automatically on {}", 
                    request.getEffectiveDate(), request.getEffectiveDate());
        }

        // Create new salary
        Salary salary = Salary.builder()
                .employeeId(employeeId)
                .baseSalary(request.getBaseSalary())
                .grossSalary(request.getGrossSalary())
                .currency(request.getCurrency())
                .payFrequency(request.getPayFrequency())
                .effectiveDate(request.getEffectiveDate())
                .endDate(request.getEndDate())
                .active(shouldBeActive)
                .build();

        Salary saved = salaryRepository.save(salary);
        log.info("Created new salary: {} for employee: {}", saved.getId(), employeeId);

        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public SalaryResponse updateSalary(Long id, UpdateSalaryRequest request) {
        log.info("Updating salary: {}", id);

        Salary salary = salaryRepository.findById(id)
                .orElseThrow(() -> new SalaryNotFoundException("Salary not found with id: " + id));

        if (salary.isDeleted()) {
            throw new IllegalArgumentException("Cannot update deleted salary");
        }

        // Update fields if provided
        if (request.getBaseSalary() != null) {
            salary.setBaseSalary(request.getBaseSalary());
        }

        if (request.getGrossSalary() != null) {
            salary.setGrossSalary(request.getGrossSalary());
        }

        // Validate grossSalary >= baseSalary after update
        if (salary.getGrossSalary().compareTo(salary.getBaseSalary()) < 0) {
            throw new IllegalArgumentException("Gross salary must be greater than or equal to base salary");
        }

        if (request.getCurrency() != null) {
            salary.setCurrency(request.getCurrency());
        }

        if (request.getPayFrequency() != null) {
            salary.setPayFrequency(request.getPayFrequency());
        }

        if (request.getEffectiveDate() != null) {
            salary.setEffectiveDate(request.getEffectiveDate());
        }

        if (request.getEndDate() != null) {
            salary.setEndDate(request.getEndDate());
        }

        if (request.getActive() != null) {
            salary.setActive(request.getActive());
        }

        Salary updated = salaryRepository.save(salary);
        log.info("Updated salary: {}", id);

        return mapToResponse(updated);
    }

    @Override
    @Transactional
    public void deleteSalary(Long id) {
        log.info("Deleting salary: {}", id);

        Salary salary = salaryRepository.findById(id)
                .orElseThrow(() -> new SalaryNotFoundException("Salary not found with id: " + id));

        if (salary.isDeleted()) {
            throw new IllegalArgumentException("Salary already deleted");
        }

        salary.softDelete();
        salaryRepository.save(salary);

        log.info("Soft deleted salary: {}", id);
    }

    /**
     * Map Salary entity to SalaryResponse
     */
    private SalaryResponse mapToResponse(Salary salary) {
        SalaryResponse.SalaryResponseBuilder builder = SalaryResponse.builder()
                .id(salary.getId())
                .employeeId(salary.getEmployeeId())
                .baseSalary(salary.getBaseSalary())
                .grossSalary(salary.getGrossSalary())
                .currency(salary.getCurrency())
                .payFrequency(salary.getPayFrequency())
                .effectiveDate(salary.getEffectiveDate())
                .endDate(salary.getEndDate())
                .active(salary.getActive())
                .createdAt(salary.getCreatedAt())
                .updatedAt(salary.getUpdatedAt());

        // Fetch employee info từ Employee Service
        try {
            Map<String, String> employeeInfo = employeeServiceClient.getEmployeeInfo(salary.getEmployeeId());
            if (employeeInfo != null) {
                builder.employeeName(employeeInfo.get("employeeName"));
                builder.employeeCode(employeeInfo.get("employeeCode"));
            }
        } catch (Exception e) {
            log.warn("Failed to fetch employee info for employeeId {}: {}",
                    salary.getEmployeeId(), e.getMessage());
        }

        return builder.build();
    }

    @Override
    @Transactional
    public SalaryResponse autoCreateSalaryFromBaseSalary(Long employeeId, java.math.BigDecimal baseSalary) {
        log.info("Auto-creating salary for employee: {} with baseSalary: {}", employeeId, baseSalary);

        // Kiểm tra xem nhân viên đã có salary active chưa
        Optional<Salary> existingSalary = salaryRepository.findCurrentSalaryByEmployee(employeeId);
        if (existingSalary.isPresent()) {
            log.info("Employee {} already has active salary: {}, skipping auto-create", employeeId, existingSalary.get().getId());
            return mapToResponse(existingSalary.get());
        }

        // Tạo salary mới với baseSalary = grossSalary (mặc định)
        CreateSalaryRequest request = CreateSalaryRequest.builder()
                .baseSalary(baseSalary)
                .grossSalary(baseSalary) // Mặc định gross = base
                .currency("VND")
                .payFrequency(com.godteam.services.payrollservice.enums.PayFrequency.MONTHLY)
                .effectiveDate(LocalDate.now())
                .active(true)
                .build();

        return createSalary(employeeId, request);
    }

    @Override
    @Transactional
    public SalaryResponse updateSalaryOnPromotion(Long employeeId, java.math.BigDecimal newBaseSalary, java.time.LocalDate effectiveDate) {
        log.info("Updating salary on promotion for employee: {} with newBaseSalary: {} and effectiveDate: {}", 
                employeeId, newBaseSalary, effectiveDate);

        // Validate effective date is not before today
        LocalDate today = LocalDate.now();
        if (effectiveDate.isBefore(today)) {
            throw new IllegalArgumentException("Effective date cannot be before today");
        }

        // Lấy salary hiện tại
        Optional<Salary> currentSalaryOpt = salaryRepository.findCurrentSalaryByEmployee(employeeId);
        
        if (currentSalaryOpt.isEmpty()) {
            // Không có salary hiện tại → tạo mới
            log.info("No current salary found for employee: {}, creating new salary", employeeId);
            
            // Xác định active status: nếu effectiveDate trong tương lai → active = false
            // Scheduler sẽ tự động kích hoạt khi đến effectiveDate
            boolean shouldBeActive = !effectiveDate.isAfter(today);
            if (effectiveDate.isAfter(today)) {
                log.info("New salary will be created as inactive (effectiveDate: {} is in the future). Will be activated automatically on {}", 
                        effectiveDate, effectiveDate);
            }
            
            CreateSalaryRequest request = CreateSalaryRequest.builder()
                    .baseSalary(newBaseSalary)
                    .grossSalary(newBaseSalary) // Mặc định gross = base
                    .currency("VND")
                    .payFrequency(com.godteam.services.payrollservice.enums.PayFrequency.MONTHLY)
                    .effectiveDate(effectiveDate)
                    .active(shouldBeActive)
                    .build();
            return createSalary(employeeId, request);
        }

        Salary currentSalary = currentSalaryOpt.get();
        java.math.BigDecimal currentBaseSalary = currentSalary.getBaseSalary();

        // So sánh baseSalary cũ vs mới
        if (currentBaseSalary.compareTo(newBaseSalary) == 0) {
            // BaseSalary không thay đổi → không tạo salary mới
            log.info("BaseSalary unchanged for employee: {} (current: {}, new: {}), no new salary created", 
                    employeeId, currentBaseSalary, newBaseSalary);
            return null;
        }

        // BaseSalary thay đổi → tạo salary mới
        log.info("BaseSalary changed for employee: {} (current: {}, new: {}), creating new salary", 
                employeeId, currentBaseSalary, newBaseSalary);

        // Deactivate salary cũ: endDate = effectiveDate - 1 ngày (không có gap)
        LocalDate oldSalaryEndDate = effectiveDate.minusDays(1);
        currentSalary.setActive(false);
        currentSalary.setEndDate(oldSalaryEndDate);
        salaryRepository.save(currentSalary);
        log.info("Deactivated previous salary: {} with endDate: {}", currentSalary.getId(), oldSalaryEndDate);

        // Xác định active status: nếu effectiveDate trong tương lai → active = false
        // Scheduler sẽ tự động kích hoạt khi đến effectiveDate
        boolean shouldBeActive = !effectiveDate.isAfter(today);
        if (effectiveDate.isAfter(today)) {
            log.info("New salary will be created as inactive (effectiveDate: {} is in the future). Will be activated automatically on {}", 
                    effectiveDate, effectiveDate);
        }

        // Tạo salary mới
        CreateSalaryRequest request = CreateSalaryRequest.builder()
                .baseSalary(newBaseSalary)
                .grossSalary(newBaseSalary) // Mặc định gross = base
                .currency("VND")
                .payFrequency(com.godteam.services.payrollservice.enums.PayFrequency.MONTHLY)
                .effectiveDate(effectiveDate)
                .active(shouldBeActive)
                .build();

        SalaryResponse newSalary = createSalary(employeeId, request);
        log.info("Created new salary: {} for employee: {} on promotion (active: {})", 
                newSalary.getId(), employeeId, shouldBeActive);
        
        return newSalary;
    }
}

