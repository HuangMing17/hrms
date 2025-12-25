package com.godteam.services.departmentservice.service;

import com.godteam.services.departmentservice.dto.request.CreateDepartmentRequest;
import com.godteam.services.departmentservice.dto.request.UpdateDepartmentRequest;
import com.godteam.services.departmentservice.dto.response.DepartmentResponse;
import com.godteam.services.departmentservice.dto.response.DepartmentStatisticsResponse;
import com.godteam.services.departmentservice.entity.Department;
import com.godteam.services.departmentservice.exception.DepartmentNotFoundException;
import com.godteam.services.departmentservice.repository.DepartmentRepository;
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
 * Service xử lý business logic cho Department
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final PositionRepository positionRepository;
    private final org.springframework.cache.CacheManager cacheManager;

    /**
     * Tạo department mới
     */
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "departments", allEntries = true),
            @CacheEvict(value = "positions", allEntries = true) // Evict position cache when new department created
    })
    public DepartmentResponse createDepartment(CreateDepartmentRequest request) {
        // Clear all department cache to prevent stale data
        if (cacheManager != null) {
            var cache = cacheManager.getCache("departments");
            if (cache != null) {
                cache.clear();
                log.debug("Cleared all department cache entries");
            }
        }

        log.info("Creating new department: {}", request.getCode());

        // Check code exists
        if (departmentRepository.existsByCode(request.getCode())) {
            throw new RuntimeException("Department code already exists: " + request.getCode());
        }

        // Create department
        Department department = Department.builder()
                .name(request.getName())
                .code(request.getCode())
                .description(request.getDescription())
                .managerId(request.getManagerId())
                .parentDepartmentId(request.getParentDepartmentId())
                .active(request.getActive() != null ? request.getActive() : true)
                .build();

        department = departmentRepository.save(department);
        log.info("Department created successfully: {}", department.getCode());

        return mapToResponse(department);
    }

    /**
     * Cập nhật department
     */
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "departments", key = "'department:' + (#id != null ? #id.toString() : 'null')"),
            @CacheEvict(value = "departments", key = "'department:code:' + (#result != null && #result.code != null ? #result.code : 'null')", condition = "#result != null"),
            @CacheEvict(value = "departments", allEntries = true), // Evict list caches
            @CacheEvict(value = "positions", allEntries = true) // Evict position cache when department changes
                                                                // (positions have departmentId)
    })
    public DepartmentResponse updateDepartment(Long id, UpdateDepartmentRequest request) {
        log.info("Updating department: {}", id);

        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new DepartmentNotFoundException("Department not found with id: " + id));

        if (department.isDeleted()) {
            throw new RuntimeException("Cannot update deleted department");
        }

        if (request.getName() != null) {
            department.setName(request.getName());
        }
        if (request.getDescription() != null) {
            department.setDescription(request.getDescription());
        }
        // Update managerId: always set it from request (including null to remove
        // manager)
        // Frontend should always send managerId in request body (even if null)
        // Since frontend always includes managerId in update request, we can always
        // update it
        department.setManagerId(request.getManagerId()); // Allow null to remove manager

        // Update parentDepartmentId: always set it from request (including null to
        // remove parent)
        department.setParentDepartmentId(request.getParentDepartmentId()); // Allow null to remove parent

        if (request.getActive() != null) {
            department.setActive(request.getActive());
        }

        department = departmentRepository.save(department);
        log.info("Department updated successfully: {}", department.getCode());

        return mapToResponse(department);
    }

    /**
     * Lấy department theo ID
     */
    @Transactional(readOnly = true)
    @Cacheable(value = "departments", key = "'department:' + (#id != null ? #id.toString() : 'null')", unless = "#result == null || #id == null")
    public DepartmentResponse getDepartmentById(Long id) {
        log.debug("Getting department by id: {}", id);
        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new DepartmentNotFoundException("Department not found with id: " + id));

        log.debug("Found department: id={}, name={}, code={}", department.getId(), department.getName(),
                department.getCode());

        if (department.isDeleted()) {
            throw new RuntimeException("Department has been deleted");
        }

        DepartmentResponse response = mapToResponse(department);
        log.debug("Mapped response: id={}, name={}", response.getId(), response.getName());

        // Verify response ID matches requested ID - CRITICAL VALIDATION
        if (!response.getId().equals(id)) {
            log.error(
                    "CRITICAL CACHE BUG: Response ID {} does not match requested ID {}! This indicates cache corruption.",
                    response.getId(), id);
            log.error("Clearing cache for key 'department:{}' and returning fresh data from database", id);
            // Force clear cache for this specific key
            if (cacheManager != null) {
                var cache = cacheManager.getCache("departments");
                if (cache != null) {
                    cache.evict("department:" + id.toString());
                }
            }
            // Return fresh data directly from database (bypass cache)
            return mapToResponse(department);
        }

        return response;
    }

    /**
     * Lấy department theo code
     */
    @Transactional(readOnly = true)
    @Cacheable(value = "departments", key = "'department:code:' + (#code != null ? #code : 'null')", unless = "#result == null || #code == null")
    public DepartmentResponse getDepartmentByCode(String code) {
        Department department = departmentRepository.findByCode(code)
                .orElseThrow(() -> new DepartmentNotFoundException("Department not found with code: " + code));

        if (department.isDeleted()) {
            throw new RuntimeException("Department has been deleted");
        }

        return mapToResponse(department);
    }

    /**
     * Lấy tất cả departments active
     * Note: Caching disabled for List methods due to Jackson deserialization issues
     * with activateDefaultTyping
     */
    @Transactional(readOnly = true)
    // @Cacheable(value = "departments", key = "'departments:active'", unless =
    // "#result == null || #result.isEmpty()")
    public List<DepartmentResponse> getAllActiveDepartments() {
        return departmentRepository.findActiveDepartments().stream()
                .map(this::mapToResponse)
                .toList();
    }

    /**
     * Lấy departments theo parent
     * Note: Caching disabled for List methods
     */
    @Transactional(readOnly = true)
    // @Cacheable(value = "departments", key = "'departments:parent:' + #parentId",
    // unless = "#result == null || #result.isEmpty()")
    public List<DepartmentResponse> getDepartmentsByParent(Long parentId) {
        return departmentRepository.findByParentDepartmentId(parentId).stream()
                .map(this::mapToResponse)
                .toList();
    }

    /**
     * Lấy root departments (không có parent)
     * Note: Caching disabled for List methods
     */
    @Transactional(readOnly = true)
    // @Cacheable(value = "departments", key = "'departments:root'", unless =
    // "#result == null || #result.isEmpty()")
    public List<DepartmentResponse> getRootDepartments() {
        return departmentRepository.findAllActive().stream()
                .filter(d -> d.getParentDepartmentId() == null)
                .map(this::mapToResponse)
                .toList();
    }

    /**
     * Xóa department (soft delete)
     */
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "departments", key = "'department:' + (#id != null ? #id.toString() : 'null')"),
            @CacheEvict(value = "departments", allEntries = true), // Evict list caches
            @CacheEvict(value = "positions", allEntries = true) // Evict position cache when department deleted
    })
    public void deleteDepartment(Long id) {
        log.info("Deleting department: {}", id);

        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new DepartmentNotFoundException("Department not found with id: " + id));

        if (department.isDeleted()) {
            throw new RuntimeException("Department already deleted");
        }

        department.softDelete();
        department.setActive(false);
        departmentRepository.save(department);

        log.info("Department deleted successfully: {}", department.getCode());
    }

    /**
     * Gán trưởng phòng cho department
     */
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "departments", key = "'department:' + (#departmentId != null ? #departmentId.toString() : 'null')"),
            @CacheEvict(value = "departments", allEntries = true), // Evict list caches
            @CacheEvict(value = "positions", allEntries = true) // Evict position cache when department changes
    })
    public DepartmentResponse assignManager(Long departmentId, Long managerId) {
        log.info("Assigning manager {} to department {}", managerId, departmentId);

        Department department = departmentRepository.findById(departmentId)
                .orElseThrow(() -> new DepartmentNotFoundException("Department not found with id: " + departmentId));

        if (department.isDeleted()) {
            throw new RuntimeException("Cannot assign manager to deleted department");
        }

        // Validate managerId (có thể gọi employee-service để validate nếu cần)
        // Hiện tại chỉ lưu managerId, validation có thể làm ở frontend hoặc thêm
        // EmployeeServiceClient

        department.setManagerId(managerId);
        department = departmentRepository.save(department);

        log.info("Manager assigned successfully to department: {}", department.getCode());

        return mapToResponse(department);
    }

    /**
     * Xóa trưởng phòng khỏi department
     */
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "departments", key = "'department:' + (#departmentId != null ? #departmentId.toString() : 'null')"),
            @CacheEvict(value = "departments", allEntries = true), // Evict list caches
            @CacheEvict(value = "positions", allEntries = true) // Evict position cache when department changes
    })
    public DepartmentResponse removeManager(Long departmentId) {
        log.info("Removing manager from department {}", departmentId);

        Department department = departmentRepository.findById(departmentId)
                .orElseThrow(() -> new DepartmentNotFoundException("Department not found with id: " + departmentId));

        if (department.isDeleted()) {
            throw new RuntimeException("Cannot remove manager from deleted department");
        }

        department.setManagerId(null);
        department = departmentRepository.save(department);

        log.info("Manager removed successfully from department: {}", department.getCode());

        return mapToResponse(department);
    }

    /**
     * Kích hoạt department
     */
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "departments", key = "'department:' + (#id != null ? #id.toString() : 'null')"),
            @CacheEvict(value = "departments", allEntries = true), // Evict list caches
            @CacheEvict(value = "positions", allEntries = true) // Evict position cache when department activated
    })
    public DepartmentResponse activateDepartment(Long id) {
        log.info("Activating department: {}", id);

        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new DepartmentNotFoundException("Department not found with id: " + id));

        if (department.isDeleted()) {
            throw new RuntimeException("Cannot activate deleted department");
        }

        department.setActive(true);
        department = departmentRepository.save(department);

        log.info("Department activated successfully: {}", department.getCode());

        return mapToResponse(department);
    }

    /**
     * Vô hiệu hóa department
     */
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "departments", key = "'department:' + (#id != null ? #id.toString() : 'null')"),
            @CacheEvict(value = "departments", allEntries = true), // Evict list caches
            @CacheEvict(value = "positions", allEntries = true) // Evict position cache when department deactivated
    })
    public DepartmentResponse deactivateDepartment(Long id) {
        log.info("Deactivating department: {}", id);

        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new DepartmentNotFoundException("Department not found with id: " + id));

        if (department.isDeleted()) {
            throw new RuntimeException("Cannot deactivate deleted department");
        }

        department.setActive(false);
        department = departmentRepository.save(department);

        log.info("Department deactivated successfully: {}", department.getCode());

        return mapToResponse(department);
    }

    /**
     * Tìm kiếm departments
     */
    @Transactional(readOnly = true)
    public List<DepartmentResponse> searchDepartments(String keyword) {
        log.info("Searching departments with keyword: {}", keyword);

        if (keyword == null || keyword.trim().isEmpty()) {
            return getAllActiveDepartments();
        }

        List<Department> departments = departmentRepository.searchByName(keyword.trim());
        return departments.stream()
                .map(this::mapToResponse)
                .toList();
    }

    /**
     * Lấy thống kê department
     */
    @Transactional(readOnly = true)
    public DepartmentStatisticsResponse getDepartmentStatistics(Long id) {
        log.info("Getting statistics for department: {}", id);

        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new DepartmentNotFoundException("Department not found with id: " + id));

        if (department.isDeleted()) {
            throw new RuntimeException("Department has been deleted");
        }

        // Đếm sub-departments
        Long subDepartmentsCount = (long) departmentRepository.findByParentDepartmentId(id).size();

        // Đếm positions
        Long totalPositions = (long) positionRepository.findByDepartmentId(id).size();
        Long activePositions = (long) positionRepository.findByDepartmentId(id).stream()
                .filter(p -> p.getActive() != null && p.getActive())
                .count();

        // Employee statistics - cần gọi employee-service để lấy chính xác
        // Hiện tại chỉ trả về null, frontend có thể gọi employee-service riêng
        return DepartmentStatisticsResponse.builder()
                .departmentId(department.getId())
                .departmentName(department.getName())
                .departmentCode(department.getCode())
                .totalEmployees(null) // Cần gọi employee-service
                .activeEmployees(null) // Cần gọi employee-service
                .inactiveEmployees(null) // Cần gọi employee-service
                .totalPositions(totalPositions)
                .activePositions(activePositions)
                .subDepartmentsCount(subDepartmentsCount)
                .hasManager(department.getManagerId() != null)
                .managerId(department.getManagerId())
                .build();
    }

    /**
     * Map Department entity to DepartmentResponse
     */
    private DepartmentResponse mapToResponse(Department department) {
        return DepartmentResponse.builder()
                .id(department.getId())
                .name(department.getName())
                .code(department.getCode())
                .description(department.getDescription())
                .managerId(department.getManagerId())
                .parentDepartmentId(department.getParentDepartmentId())
                .active(department.getActive())
                .createdAt(department.getCreatedAt())
                .updatedAt(department.getUpdatedAt())
                .build();
    }
}
