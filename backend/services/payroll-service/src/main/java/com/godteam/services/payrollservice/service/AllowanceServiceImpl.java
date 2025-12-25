package com.godteam.services.payrollservice.service;

import com.godteam.services.payrollservice.dto.request.CreateAllowanceRequest;
import com.godteam.services.payrollservice.dto.request.UpdateAllowanceRequest;
import com.godteam.services.payrollservice.dto.response.AllowanceResponse;
import com.godteam.services.payrollservice.entity.Allowance;
import com.godteam.services.payrollservice.exception.PayrollNotFoundException;
import com.godteam.services.payrollservice.repository.AllowanceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Service implementation cho Allowance
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AllowanceServiceImpl implements AllowanceService {

    private final AllowanceRepository allowanceRepository;
    private final org.springframework.cache.CacheManager cacheManager;

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "allowances", allEntries = true) // Evict list cache
    })
    public AllowanceResponse createAllowance(CreateAllowanceRequest request) {
        // Clear all allowance cache to prevent stale data
        if (cacheManager != null) {
            var cache = cacheManager.getCache("allowances");
            if (cache != null) {
                cache.clear();
                log.debug("Cleared all allowance cache entries");
            }
        }
        log.info("Creating allowance: {}", request.getName());

        Allowance allowance = Allowance.builder()
                .name(request.getName())
                .description(request.getDescription())
                .type(request.getType())
                .amount(request.getAmount())
                .taxable(request.getTaxable() != null ? request.getTaxable() : true)
                .active(request.getActive() != null ? request.getActive() : true)
                .build();

        allowance = allowanceRepository.save(allowance);
        log.info("Allowance created successfully with ID: {}", allowance.getId());

        return mapToResponse(allowance);
    }

    @Override
    @Transactional(readOnly = true)
    // Note: List caching disabled due to Jackson deserialization issues with
    // activateDefaultTyping
    // TODO: Consider implementing Wrapper Class approach (e.g.,
    // AllowanceListResponse) for future List caching
    // See REDIS_LIST_CACHING_FUTURE.md for implementation guide
    public List<AllowanceResponse> getAllAllowances() {
        log.info("Getting all allowances");
        List<Allowance> allowances = allowanceRepository.findActiveAllowances();
        return allowances.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    @Cacheable(value = "allowances", key = "'allowance:' + (#id != null ? #id.toString() : 'null')", unless = "#result == null || #id == null")
    public AllowanceResponse getAllowanceById(Long id) {
        log.debug("Getting allowance by ID: {}", id);
        Allowance allowance = allowanceRepository.findById(id)
                .orElseThrow(() -> new PayrollNotFoundException("Allowance not found with ID: " + id));

        AllowanceResponse response = mapToResponse(allowance);
        log.debug("Mapped response: id={}, name={}", response.getId(), response.getName());

        // Verify response ID matches requested ID - CRITICAL VALIDATION
        if (!response.getId().equals(id)) {
            log.error(
                    "CRITICAL CACHE BUG: Response ID {} does not match requested ID {}! This indicates cache corruption.",
                    response.getId(), id);
            log.error("Clearing cache for key 'allowance:{}' and returning fresh data from database", id);
            // Force clear cache for this specific key
            if (cacheManager != null) {
                var cache = cacheManager.getCache("allowances");
                if (cache != null) {
                    cache.evict("allowance:" + id.toString());
                }
            }
            // Return fresh data directly from database (bypass cache)
            return mapToResponse(allowance);
        }

        return response;
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "allowances", key = "'allowance:' + (#id != null ? #id.toString() : 'null')"),
            @CacheEvict(value = "allowances", allEntries = true) // Evict list cache
    })
    public AllowanceResponse updateAllowance(Long id, UpdateAllowanceRequest request) {
        log.info("Updating allowance: {}", id);

        Allowance allowance = allowanceRepository.findById(id)
                .orElseThrow(() -> new PayrollNotFoundException("Allowance not found with ID: " + id));

        if (allowance.isDeleted()) {
            throw new RuntimeException("Cannot update deleted allowance");
        }

        // Cập nhật các trường nếu có
        if (request.getName() != null && !request.getName().trim().isEmpty()) {
            allowance.setName(request.getName());
        }
        if (request.getDescription() != null) {
            allowance.setDescription(request.getDescription());
        }
        if (request.getType() != null) {
            allowance.setType(request.getType());
        }
        if (request.getAmount() != null) {
            allowance.setAmount(request.getAmount());
        }
        if (request.getTaxable() != null) {
            allowance.setTaxable(request.getTaxable());
        }
        if (request.getActive() != null) {
            allowance.setActive(request.getActive());
        }

        allowance = allowanceRepository.save(allowance);
        log.info("Allowance updated successfully with ID: {}", id);

        return mapToResponse(allowance);
    }

    @Override
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "allowances", key = "'allowance:' + (#id != null ? #id.toString() : 'null')"),
            @CacheEvict(value = "allowances", allEntries = true) // Evict list cache
    })
    public void deleteAllowance(Long id) {
        log.info("Deleting allowance with ID: {}", id);
        Allowance allowance = allowanceRepository.findById(id)
                .orElseThrow(() -> new PayrollNotFoundException("Allowance not found with ID: " + id));

        allowance.setDeleted(true);
        allowance.setActive(false);
        allowanceRepository.save(allowance);
        log.info("Allowance deleted successfully with ID: {}", id);
    }

    private AllowanceResponse mapToResponse(Allowance allowance) {
        return AllowanceResponse.builder()
                .id(allowance.getId())
                .name(allowance.getName())
                .description(allowance.getDescription())
                .type(allowance.getType())
                .amount(allowance.getAmount())
                .taxable(allowance.getTaxable())
                .active(allowance.getActive())
                .createdAt(allowance.getCreatedAt())
                .updatedAt(allowance.getUpdatedAt())
                .build();
    }
}
