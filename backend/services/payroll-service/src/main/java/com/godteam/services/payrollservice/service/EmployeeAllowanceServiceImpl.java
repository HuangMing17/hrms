package com.godteam.services.payrollservice.service;

import com.godteam.services.payrollservice.dto.request.CreateEmployeeAllowanceRequest;
import com.godteam.services.payrollservice.dto.request.UpdateEmployeeAllowanceRequest;
import com.godteam.services.payrollservice.dto.response.EmployeeAllowanceResponse;
import com.godteam.services.payrollservice.entity.Allowance;
import com.godteam.services.payrollservice.entity.EmployeeAllowance;
import com.godteam.services.payrollservice.exception.PayrollNotFoundException;
import com.godteam.services.payrollservice.repository.AllowanceRepository;
import com.godteam.services.payrollservice.repository.EmployeeAllowanceRepository;
import com.godteam.services.payrollservice.client.EmployeeServiceClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Service implementation cho Employee Allowance Management
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmployeeAllowanceServiceImpl implements EmployeeAllowanceService {

    private final EmployeeAllowanceRepository employeeAllowanceRepository;
    private final AllowanceRepository allowanceRepository;
    private final EmployeeServiceClient employeeServiceClient;
    private final org.springframework.cache.CacheManager cacheManager;

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "employeeAllowances", key = "'employee:' + (#request != null && #request.employeeId != null ? #request.employeeId.toString() : 'null')"),
            @CacheEvict(value = "employeeAllowances", allEntries = true) // Evict list cache
    })
    public EmployeeAllowanceResponse createEmployeeAllowance(CreateEmployeeAllowanceRequest request) {
        // Clear all employee allowance cache to prevent stale data
        if (cacheManager != null) {
            var cache = cacheManager.getCache("employeeAllowances");
            if (cache != null) {
                cache.clear();
                log.debug("Cleared all employee allowance cache entries");
            }
        }

        log.info("Creating employee allowance for employee: {}, allowance: {}",
                request.getEmployeeId(), request.getAllowanceId());

        // Kiểm tra allowance tồn tại
        Allowance allowance = allowanceRepository.findById(request.getAllowanceId())
                .orElseThrow(() -> new PayrollNotFoundException(
                        "Allowance not found with ID: " + request.getAllowanceId()));

        if (!allowance.getActive() || allowance.isDeleted()) {
            throw new RuntimeException("Allowance is not active");
        }

        // Kiểm tra xem đã có phụ cấp này cho nhân viên tại ngày này chưa
        List<EmployeeAllowance> existing = employeeAllowanceRepository
                .findByEmployeeId(request.getEmployeeId());
        boolean duplicate = existing.stream()
                .anyMatch(ea -> ea.getAllowance().getId().equals(request.getAllowanceId())
                        && ea.getEffectiveDate().equals(request.getEffectiveDate())
                        && !ea.isDeleted());

        if (duplicate) {
            throw new RuntimeException(
                    "Employee already has this allowance on " + request.getEffectiveDate());
        }

        // Tạo employee allowance
        // Set amount = customAmount nếu có, hoặc allowance.amount để tương thích với
        // schema
        BigDecimal amountValue = request.getCustomAmount() != null
                ? request.getCustomAmount()
                : allowance.getAmount();

        EmployeeAllowance employeeAllowance = EmployeeAllowance.builder()
                .employeeId(request.getEmployeeId())
                .allowance(allowance)
                .customAmount(request.getCustomAmount())
                .amount(amountValue) // Set amount để tương thích với schema hiện có
                .effectiveDate(request.getEffectiveDate())
                .endDate(request.getEndDate())
                .notes(request.getNotes())
                .build();

        employeeAllowance = employeeAllowanceRepository.save(employeeAllowance);
        log.info("Employee allowance created successfully with ID: {}", employeeAllowance.getId());

        return mapToResponse(employeeAllowance);
    }

    @Override
    @Transactional(readOnly = true)
    // Note: List caching disabled due to Jackson deserialization issues with
    // activateDefaultTyping
    // TODO: Consider implementing Wrapper Class approach (e.g.,
    // EmployeeAllowanceListResponse) for future List caching
    // See REDIS_LIST_CACHING_FUTURE.md for implementation guide
    public List<EmployeeAllowanceResponse> getEmployeeAllowances(Long employeeId) {
        log.info("Getting all allowances for employee: {}", employeeId);
        List<EmployeeAllowance> employeeAllowances = employeeAllowanceRepository
                .findByEmployeeId(employeeId);
        return employeeAllowances.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "employeeAllowances", key = "'employeeAllowance:' + (#id != null ? #id.toString() : 'null')", unless = "#result == null || #id == null")
    public EmployeeAllowanceResponse getEmployeeAllowanceById(Long id) {
        log.debug("Getting employee allowance by ID: {}", id);
        EmployeeAllowance employeeAllowance = employeeAllowanceRepository.findById(id)
                .orElseThrow(() -> new PayrollNotFoundException(
                        "Employee allowance not found with ID: " + id));

        EmployeeAllowanceResponse response = mapToResponse(employeeAllowance);
        log.debug("Mapped response: id={}, employeeId={}", response.getId(), response.getEmployeeId());

        // Verify response ID matches requested ID - CRITICAL VALIDATION
        if (!response.getId().equals(id)) {
            log.error(
                    "CRITICAL CACHE BUG: Response ID {} does not match requested ID {}! This indicates cache corruption.",
                    response.getId(), id);
            log.error("Clearing cache for key 'employeeAllowance:{}' and returning fresh data from database", id);
            // Force clear cache for this specific key
            if (cacheManager != null) {
                var cache = cacheManager.getCache("employeeAllowances");
                if (cache != null) {
                    cache.evict("employeeAllowance:" + id.toString());
                }
            }
            // Return fresh data directly from database (bypass cache)
            return mapToResponse(employeeAllowance);
        }

        return response;
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "employeeAllowances", key = "'employeeAllowance:' + (#id != null ? #id.toString() : 'null')"),
            @CacheEvict(value = "employeeAllowances", key = "'employee:' + (#result != null && #result.employeeId != null ? #result.employeeId.toString() : 'null')", condition = "#result != null"),
            @CacheEvict(value = "employeeAllowances", allEntries = true) // Evict list cache
    })
    public EmployeeAllowanceResponse updateEmployeeAllowance(Long id, UpdateEmployeeAllowanceRequest request) {
        log.info("Updating employee allowance: {}", id);

        EmployeeAllowance employeeAllowance = employeeAllowanceRepository.findById(id)
                .orElseThrow(() -> new PayrollNotFoundException(
                        "Employee allowance not found with ID: " + id));

        if (employeeAllowance.isDeleted()) {
            throw new RuntimeException("Cannot update deleted employee allowance");
        }

        // Cập nhật các trường
        if (request.getCustomAmount() != null) {
            employeeAllowance.setCustomAmount(request.getCustomAmount());
        }
        if (request.getEffectiveDate() != null) {
            employeeAllowance.setEffectiveDate(request.getEffectiveDate());
        }
        if (request.getEndDate() != null) {
            employeeAllowance.setEndDate(request.getEndDate());
        }
        if (request.getNotes() != null) {
            employeeAllowance.setNotes(request.getNotes());
        }

        employeeAllowance = employeeAllowanceRepository.save(employeeAllowance);
        log.info("Employee allowance updated successfully: {}", id);

        return mapToResponse(employeeAllowance);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "employeeAllowances", key = "'employeeAllowance:' + (#id != null ? #id.toString() : 'null')"),
            @CacheEvict(value = "employeeAllowances", allEntries = true) // Evict list cache and employee-specific
                                                                         // caches
    })
    public void deleteEmployeeAllowance(Long id) {
        log.info("Deleting employee allowance: {}", id);

        EmployeeAllowance employeeAllowance = employeeAllowanceRepository.findById(id)
                .orElseThrow(() -> new PayrollNotFoundException(
                        "Employee allowance not found with ID: " + id));

        if (employeeAllowance.isDeleted()) {
            throw new RuntimeException("Employee allowance already deleted");
        }

        employeeAllowance.softDelete();
        employeeAllowanceRepository.save(employeeAllowance);
        log.info("Employee allowance deleted successfully: {}", id);
    }

    /**
     * Map EmployeeAllowance entity to EmployeeAllowanceResponse
     */
    private EmployeeAllowanceResponse mapToResponse(EmployeeAllowance employeeAllowance) {
        Allowance allowance = employeeAllowance.getAllowance();
        BigDecimal actualAmount = employeeAllowance.getCustomAmount() != null
                ? employeeAllowance.getCustomAmount()
                : allowance.getAmount();

        EmployeeAllowanceResponse.EmployeeAllowanceResponseBuilder builder = EmployeeAllowanceResponse.builder()
                .id(employeeAllowance.getId())
                .employeeId(employeeAllowance.getEmployeeId())
                .allowanceId(allowance.getId())
                .allowanceName(allowance.getName())
                .allowanceType(allowance.getType())
                .allowanceAmount(allowance.getAmount())
                .customAmount(employeeAllowance.getCustomAmount())
                .actualAmount(actualAmount)
                .effectiveDate(employeeAllowance.getEffectiveDate())
                .endDate(employeeAllowance.getEndDate())
                .notes(employeeAllowance.getNotes())
                .createdAt(employeeAllowance.getCreatedAt())
                .updatedAt(employeeAllowance.getUpdatedAt());

        // Lấy thông tin nhân viên từ Employee Service
        try {
            Map<String, String> employeeInfo = employeeServiceClient.getEmployeeInfo(
                    employeeAllowance.getEmployeeId());
            if (employeeInfo != null) {
                builder.employeeName(employeeInfo.get("employeeName"));
                builder.employeeCode(employeeInfo.get("employeeCode"));
            }
        } catch (Exception e) {
            log.warn("Failed to fetch employee info for employeeId {}: {}",
                    employeeAllowance.getEmployeeId(), e.getMessage());
        }

        return builder.build();
    }
}
