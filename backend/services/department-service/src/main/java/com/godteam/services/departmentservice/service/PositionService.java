package com.godteam.services.departmentservice.service;

import com.godteam.services.departmentservice.dto.request.CreatePositionRequest;
import com.godteam.services.departmentservice.dto.request.UpdatePositionRequest;
import com.godteam.services.departmentservice.dto.response.PositionResponse;
import com.godteam.services.departmentservice.entity.Position;
import com.godteam.services.departmentservice.enums.PositionLevel;
import com.godteam.services.departmentservice.exception.PositionNotFoundException;
import com.godteam.services.departmentservice.repository.PositionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Service xử lý business logic cho Position
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PositionService {

    private final PositionRepository positionRepository;
    private final org.springframework.cache.CacheManager cacheManager;

    /**
     * Tạo position mới
     */
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "positions", allEntries = true),
            @CacheEvict(value = "employees", allEntries = true) // Evict employee cache when new position created
    })
    public PositionResponse createPosition(CreatePositionRequest request) {
        // Clear all position cache to prevent stale data
        if (cacheManager != null) {
            var cache = cacheManager.getCache("positions");
            if (cache != null) {
                cache.clear();
                log.debug("Cleared all position cache entries");
            }
        }

        log.info("Creating new position: {}", request.getCode());

        // Check code exists
        if (positionRepository.existsByCode(request.getCode())) {
            throw new RuntimeException("Position code already exists: " + request.getCode());
        }

        // Create position
        Position position = Position.builder()
                .title(request.getTitle())
                .code(request.getCode())
                .description(request.getDescription())
                .level(request.getLevel())
                .baseSalary(request.getBaseSalary())
                .departmentId(request.getDepartmentId())
                .active(request.getActive() != null ? request.getActive() : true)
                .build();

        position = positionRepository.save(position);
        log.info("Position created successfully: {}", position.getCode());

        return mapToResponse(position);
    }

    /**
     * Cập nhật position
     */
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "positions", key = "'position:' + (#id != null ? #id.toString() : 'null')"),
            @CacheEvict(value = "positions", key = "'position:code:' + (#result != null && #result.code != null ? #result.code : 'null')", condition = "#result != null"),
            @CacheEvict(value = "positions", allEntries = true), // Evict list caches
            @CacheEvict(value = "employees", allEntries = true) // Evict employee cache when position changes (employees
                                                                // have denormalized position data)
    })
    public PositionResponse updatePosition(Long id, UpdatePositionRequest request) {
        log.info("Updating position: {}", id);

        Position position = positionRepository.findById(id)
                .orElseThrow(() -> new PositionNotFoundException("Position not found with id: " + id));

        if (position.isDeleted()) {
            throw new RuntimeException("Cannot update deleted position");
        }

        if (request.getTitle() != null) {
            position.setTitle(request.getTitle());
        }
        if (request.getDescription() != null) {
            position.setDescription(request.getDescription());
        }
        if (request.getLevel() != null) {
            position.setLevel(request.getLevel());
        }
        if (request.getBaseSalary() != null) {
            position.setBaseSalary(request.getBaseSalary());
        }
        if (request.getDepartmentId() != null) {
            position.setDepartmentId(request.getDepartmentId());
        }
        if (request.getActive() != null) {
            position.setActive(request.getActive());
        }

        position = positionRepository.save(position);
        log.info("Position updated successfully: {}", position.getCode());

        return mapToResponse(position);
    }

    /**
     * Lấy position theo ID
     */
    @Transactional(readOnly = true)
    @Cacheable(value = "positions", key = "'position:' + (#id != null ? #id.toString() : 'null')", unless = "#result == null || #id == null")
    public PositionResponse getPositionById(Long id) {
        log.debug("Getting position by id: {}", id);
        Position position = positionRepository.findById(id)
                .orElseThrow(() -> new PositionNotFoundException("Position not found with id: " + id));

        if (position.isDeleted()) {
            throw new RuntimeException("Position has been deleted");
        }

        PositionResponse response = mapToResponse(position);
        log.debug("Mapped response: id={}, title={}", response.getId(), response.getTitle());

        // Verify response ID matches requested ID - CRITICAL VALIDATION
        if (!response.getId().equals(id)) {
            log.error(
                    "CRITICAL CACHE BUG: Response ID {} does not match requested ID {}! This indicates cache corruption.",
                    response.getId(), id);
            log.error("Clearing cache for key 'position:{}' and returning fresh data from database", id);
            // Force clear cache for this specific key
            if (cacheManager != null) {
                var cache = cacheManager.getCache("positions");
                if (cache != null) {
                    cache.evict("position:" + id.toString());
                }
            }
            // Return fresh data directly from database (bypass cache)
            return mapToResponse(position);
        }

        return response;
    }

    /**
     * Lấy position theo code
     */
    @Transactional(readOnly = true)
    @Cacheable(value = "positions", key = "'position:code:' + (#code != null ? #code : 'null')", unless = "#result == null || #code == null")
    public PositionResponse getPositionByCode(String code) {
        Position position = positionRepository.findByCode(code)
                .orElseThrow(() -> new PositionNotFoundException("Position not found with code: " + code));

        if (position.isDeleted()) {
            throw new RuntimeException("Position has been deleted");
        }

        return mapToResponse(position);
    }

    /**
     * Lấy tất cả positions active
     * Note: Caching disabled for List methods
     */
    @Transactional(readOnly = true)
    // @Cacheable(value = "positions", key = "'positions:active'", unless = "#result
    // == null || #result.isEmpty()")
    public List<PositionResponse> getAllActivePositions() {
        return positionRepository.findActivePositions().stream()
                .map(this::mapToResponse)
                .toList();
    }

    /**
     * Lấy positions theo department
     * Note: Caching disabled for List methods
     */
    @Transactional(readOnly = true)
    // @Cacheable(value = "positions", key = "'positions:department:' +
    // #departmentId", unless = "#result == null || #result.isEmpty()")
    public List<PositionResponse> getPositionsByDepartment(Long departmentId) {
        return positionRepository.findByDepartmentId(departmentId).stream()
                .map(this::mapToResponse)
                .toList();
    }

    /**
     * Lấy positions theo level
     * Note: Caching disabled for List methods
     */
    @Transactional(readOnly = true)
    // @Cacheable(value = "positions", key = "'positions:level:' + #level", unless =
    // "#result == null || #result.isEmpty()")
    public List<PositionResponse> getPositionsByLevel(PositionLevel level) {
        return positionRepository.findByLevel(level).stream()
                .map(this::mapToResponse)
                .toList();
    }

    /**
     * Tìm kiếm positions
     */
    @Transactional(readOnly = true)
    public List<PositionResponse> searchPositions(String keyword) {
        log.info("Searching positions with keyword: {}", keyword);

        if (keyword == null || keyword.trim().isEmpty()) {
            return getAllActivePositions();
        }

        List<Position> positions = positionRepository.searchByTitle(keyword.trim());
        return positions.stream()
                .map(this::mapToResponse)
                .toList();
    }

    /**
     * Xóa position (soft delete)
     */
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "positions", key = "'position:' + (#id != null ? #id.toString() : 'null')"),
            @CacheEvict(value = "positions", allEntries = true), // Evict list caches
            @CacheEvict(value = "employees", allEntries = true) // Evict employee cache when position deleted
    })
    public void deletePosition(Long id) {
        log.info("Deleting position: {}", id);

        Position position = positionRepository.findById(id)
                .orElseThrow(() -> new PositionNotFoundException("Position not found with id: " + id));

        if (position.isDeleted()) {
            throw new RuntimeException("Position already deleted");
        }

        position.softDelete();
        position.setActive(false);
        positionRepository.save(position);

        log.info("Position deleted successfully: {}", position.getCode());
    }

    /**
     * Kích hoạt position
     */
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "positions", key = "'position:' + (#id != null ? #id.toString() : 'null')"),
            @CacheEvict(value = "positions", allEntries = true), // Evict list caches
            @CacheEvict(value = "employees", allEntries = true) // Evict employee cache when position activated
    })
    public PositionResponse activatePosition(Long id) {
        log.info("Activating position: {}", id);

        Position position = positionRepository.findById(id)
                .orElseThrow(() -> new PositionNotFoundException("Position not found with id: " + id));

        if (position.isDeleted()) {
            throw new RuntimeException("Cannot activate deleted position");
        }

        position.setActive(true);
        position = positionRepository.save(position);

        log.info("Position activated successfully: {}", position.getCode());

        return mapToResponse(position);
    }

    /**
     * Vô hiệu hóa position
     */
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "positions", key = "'position:' + (#id != null ? #id.toString() : 'null')"),
            @CacheEvict(value = "positions", allEntries = true), // Evict list caches
            @CacheEvict(value = "employees", allEntries = true) // Evict employee cache when position deactivated
    })
    public PositionResponse deactivatePosition(Long id) {
        log.info("Deactivating position: {}", id);

        Position position = positionRepository.findById(id)
                .orElseThrow(() -> new PositionNotFoundException("Position not found with id: " + id));

        if (position.isDeleted()) {
            throw new RuntimeException("Cannot deactivate deleted position");
        }

        position.setActive(false);
        position = positionRepository.save(position);

        log.info("Position deactivated successfully: {}", position.getCode());

        return mapToResponse(position);
    }

    /**
     * Map Position entity to PositionResponse
     */
    private PositionResponse mapToResponse(Position position) {
        return PositionResponse.builder()
                .id(position.getId())
                .title(position.getTitle())
                .code(position.getCode())
                .description(position.getDescription())
                .level(position.getLevel())
                .baseSalary(position.getBaseSalary())
                .departmentId(position.getDepartmentId())
                .active(position.getActive())
                .createdAt(position.getCreatedAt())
                .updatedAt(position.getUpdatedAt())
                .build();
    }
}
