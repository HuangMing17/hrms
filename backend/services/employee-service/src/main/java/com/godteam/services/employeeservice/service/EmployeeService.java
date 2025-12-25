package com.godteam.services.employeeservice.service;

import com.godteam.services.employeeservice.client.AuthServiceClient;
import com.godteam.services.employeeservice.client.AuditServiceClient;
import com.godteam.services.employeeservice.client.DepartmentServiceClient;
import com.godteam.services.employeeservice.client.PayrollServiceClient;
import com.godteam.services.employeeservice.dto.request.CreateEmployeeRequest;
import com.godteam.services.employeeservice.dto.request.CreateUserRequest;
import com.godteam.services.employeeservice.dto.request.PromoteEmployeeRequest;
import com.godteam.services.employeeservice.dto.request.UpdateEmployeeRequest;
import com.godteam.services.employeeservice.dto.request.UpdateEmployeeStatusRequest;
import com.godteam.services.employeeservice.dto.response.CreateUserResponse;
import com.godteam.services.employeeservice.dto.response.EmployeeListResponse;
import com.godteam.services.employeeservice.dto.response.EmployeeResponse;
import com.godteam.services.employeeservice.dto.response.PromoteEmployeeResponse;
import com.godteam.services.employeeservice.entity.Employee;
import com.godteam.services.employeeservice.enums.EmployeeStatus;
import com.godteam.services.employeeservice.exception.EmployeeNotFoundException;
import com.godteam.services.employeeservice.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Service xử lý business logic cho Employee
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final AuthServiceClient authServiceClient;
    private final AuditServiceClient auditServiceClient;
    private final DepartmentServiceClient departmentServiceClient;
    private final PayrollServiceClient payrollServiceClient;
    private final EmailService emailService;
    private final FileStorageService fileStorageService;
    private final org.springframework.cache.CacheManager cacheManager;

    /**
     * Tạo nhân viên mới
     * Tự động tạo user account và gửi email với password reset link
     */
    @Transactional
    @CacheEvict(value = "employees", allEntries = true)
    public EmployeeResponse createEmployee(CreateEmployeeRequest request) {
        // Clear all employee cache to prevent stale data
        if (cacheManager != null) {
            var cache = cacheManager.getCache("employees");
            if (cache != null) {
                cache.clear();
                log.debug("Cleared all employee cache entries");
            }
        }

        log.info("Creating new employee: {}", request.getEmail());

        // Check email exists
        if (employeeRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new RuntimeException("Email already exists: " + request.getEmail());
        }

        // Generate employee code if not provided
        String employeeCode = generateEmployeeCode(request.getFirstName(), request.getLastName());

        Long userId = request.getUserId();

        // Sync denormalized data từ department-service (non-blocking, có fallback)
        String[] denormalizedData = syncDenormalizedData(request.getDepartmentId(), request.getPositionId());
        String departmentName = denormalizedData[0];
        String positionTitle = denormalizedData[1];
        String positionCode = denormalizedData[2];

        // Create employee
        Employee employee = Employee.builder()
                .employeeCode(employeeCode)
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .email(request.getEmail())
                .phone(request.getPhone())
                .address(request.getAddress())
                .birthDate(request.getBirthDate())
                .nationalId(request.getNationalId())
                .gender(request.getGender())
                .maritalStatus(request.getMaritalStatus())
                .hireDate(request.getHireDate())
                .status(request.getStatus() != null ? request.getStatus() : EmployeeStatus.ACTIVE)
                .avatarUrl(request.getAvatarUrl())
                .emergencyContact(request.getEmergencyContact())
                .emergencyPhone(request.getEmergencyPhone())
                .userId(userId)
                .departmentId(request.getDepartmentId())
                .positionId(request.getPositionId())
                .managerId(request.getManagerId())
                .workShiftId(request.getWorkShiftId())
                .departmentName(departmentName)
                .positionTitle(positionTitle)
                .positionCode(positionCode)
                .positionTitleUpdatedAt(LocalDateTime.now())
                // CV/Resume fields
                .educationLevel(request.getEducationLevel())
                .educationMajor(request.getEducationMajor())
                .educationSchool(request.getEducationSchool())
                .educationGraduationYear(request.getEducationGraduationYear())
                .yearsOfExperience(request.getYearsOfExperience())
                .previousExperience(request.getPreviousExperience())
                .skills(request.getSkills())
                .languages(request.getLanguages())
                .certifications(request.getCertifications())
                .bio(request.getBio())
                .linkedinUrl(request.getLinkedinUrl())
                .portfolioUrl(request.getPortfolioUrl())
                .build();

        employee = employeeRepository.save(employee);
        log.info("Employee created successfully: {}", employee.getEmployeeCode());

        // Tự động tạo salary từ position nếu có
        if (request.getPositionId() != null) {
            try {
                var positionResponse = departmentServiceClient.getPositionById(request.getPositionId());
                if (positionResponse != null && positionResponse.getBaseSalary() != null) {
                    log.info("Auto-creating salary for employee {} from position baseSalary: {}",
                            employee.getId(), positionResponse.getBaseSalary());

                    boolean salaryCreated = payrollServiceClient.autoCreateSalary(
                            employee.getId(),
                            positionResponse.getBaseSalary());

                    if (salaryCreated) {
                        log.info("Salary auto-created successfully for employee: {}", employee.getId());
                    } else {
                        log.warn("Failed to auto-create salary for employee: {}. Salary can be created manually later.",
                                employee.getId());
                    }
                } else {
                    log.warn("Position {} not found or has no baseSalary, skipping auto-create salary for employee: {}",
                            request.getPositionId(), employee.getId());
                }
            } catch (Exception e) {
                log.error("Error auto-creating salary for employee {}: {}",
                        employee.getId(), e.getMessage(), e);
                // Không throw - employee đã được tạo thành công, salary có thể tạo sau
            }
        } else {
            log.debug("No positionId provided, skipping auto-create salary for employee: {}", employee.getId());
        }

        return mapToResponse(employee);
    }

    /**
     * Cập nhật thông tin nhân viên
     */
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "employees", key = "'employee:' + (#id != null ? #id.toString() : 'null')"),
            @CacheEvict(value = "employees", key = "'employee:code:' + #result.employeeCode", condition = "#result != null"),
            @CacheEvict(value = "employees", key = "'employee:user:' + (#result != null && #result.userId != null ? #result.userId.toString() : 'null')", condition = "#result != null && #result.userId != null"),
            @CacheEvict(value = "employees", allEntries = true) // Evict list cache
    })
    public EmployeeResponse updateEmployee(Long id, UpdateEmployeeRequest request) {
        log.info("Updating employee: {}", id);

        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new EmployeeNotFoundException("Employee not found with id: " + id));

        // Check if deleted
        if (employee.isDeleted()) {
            throw new RuntimeException("Cannot update deleted employee");
        }

        // Store old email for cache eviction
        String oldEmail = employee.getEmail();

        // Update fields
        if (request.getFirstName() != null) {
            employee.setFirstName(request.getFirstName());
        }
        if (request.getLastName() != null) {
            employee.setLastName(request.getLastName());
        }
        if (request.getEmail() != null && !request.getEmail().equals(employee.getEmail())) {
            // Check email uniqueness
            if (employeeRepository.findByEmail(request.getEmail()).isPresent()) {
                throw new RuntimeException("Email already exists: " + request.getEmail());
            }
            employee.setEmail(request.getEmail());

            // Evict old email cache key
            if (oldEmail != null && !oldEmail.isEmpty()) {
                if (cacheManager != null) {
                    var cache = cacheManager.getCache("employees");
                    if (cache != null) {
                        String oldEmailKey = "employee:email:" + oldEmail.toLowerCase();
                        cache.evict(oldEmailKey);
                        log.debug("Evicted old email cache key: {}", oldEmailKey);
                    }
                }
            }
        }
        if (request.getPhone() != null) {
            employee.setPhone(request.getPhone());
        }
        if (request.getAddress() != null) {
            employee.setAddress(request.getAddress());
        }
        if (request.getBirthDate() != null) {
            employee.setBirthDate(request.getBirthDate());
        }
        if (request.getNationalId() != null) {
            employee.setNationalId(request.getNationalId());
        }
        if (request.getGender() != null) {
            employee.setGender(request.getGender());
        }
        if (request.getMaritalStatus() != null) {
            employee.setMaritalStatus(request.getMaritalStatus());
        }
        if (request.getHireDate() != null) {
            employee.setHireDate(request.getHireDate());
        }
        if (request.getTerminationDate() != null) {
            employee.setTerminationDate(request.getTerminationDate());
        }
        if (request.getStatus() != null) {
            employee.setStatus(request.getStatus());
        }
        if (request.getAvatarUrl() != null) {
            employee.setAvatarUrl(request.getAvatarUrl());
        }
        if (request.getEmergencyContact() != null) {
            employee.setEmergencyContact(request.getEmergencyContact());
        }
        if (request.getEmergencyPhone() != null) {
            employee.setEmergencyPhone(request.getEmergencyPhone());
        }
        if (request.getDepartmentId() != null) {
            employee.setDepartmentId(request.getDepartmentId());
            // Sync denormalized department data
            try {
                String[] denormalizedData = syncDenormalizedData(request.getDepartmentId(), employee.getPositionId());
                employee.setDepartmentName(denormalizedData[0]);
            } catch (Exception e) {
                log.warn("Failed to sync department name, keeping existing value: {}", e.getMessage());
            }
        }
        if (request.getPositionId() != null) {
            employee.setPositionId(request.getPositionId());
            // Sync denormalized position data
            try {
                String[] denormalizedData = syncDenormalizedData(employee.getDepartmentId(), request.getPositionId());
                employee.setPositionTitle(denormalizedData[1]);
                employee.setPositionCode(denormalizedData[2]);
                employee.setPositionTitleUpdatedAt(LocalDateTime.now());
            } catch (Exception e) {
                log.warn("Failed to sync position data, keeping existing value: {}", e.getMessage());
            }
        }
        // Update managerId: always set it from request (including null to remove
        // manager)
        // Frontend should always send managerId in request body (even if null)
        employee.setManagerId(request.getManagerId());

        if (request.getWorkShiftId() != null) {
            employee.setWorkShiftId(request.getWorkShiftId());
        } else {
            // Allow removing work shift by setting to null
            employee.setWorkShiftId(request.getWorkShiftId());
        }

        // Update CV/Resume fields
        if (request.getEducationLevel() != null) {
            employee.setEducationLevel(request.getEducationLevel());
        }
        if (request.getEducationMajor() != null) {
            employee.setEducationMajor(request.getEducationMajor());
        }
        if (request.getEducationSchool() != null) {
            employee.setEducationSchool(request.getEducationSchool());
        }
        if (request.getEducationGraduationYear() != null) {
            employee.setEducationGraduationYear(request.getEducationGraduationYear());
        }
        if (request.getYearsOfExperience() != null) {
            employee.setYearsOfExperience(request.getYearsOfExperience());
        }
        if (request.getPreviousExperience() != null) {
            employee.setPreviousExperience(request.getPreviousExperience());
        }
        if (request.getSkills() != null) {
            employee.setSkills(request.getSkills());
        }
        if (request.getLanguages() != null) {
            employee.setLanguages(request.getLanguages());
        }
        if (request.getCertifications() != null) {
            employee.setCertifications(request.getCertifications());
        }
        if (request.getBio() != null) {
            employee.setBio(request.getBio());
        }
        if (request.getLinkedinUrl() != null) {
            employee.setLinkedinUrl(request.getLinkedinUrl());
        }
        if (request.getPortfolioUrl() != null) {
            employee.setPortfolioUrl(request.getPortfolioUrl());
        }

        employee = employeeRepository.save(employee);
        log.info("Employee updated successfully: {}", employee.getEmployeeCode());

        return mapToResponse(employee);
    }

    /**
     * Internal API: cập nhật trạng thái nhân viên (dùng cho service-to-service)
     */
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "employees", key = "'employee:' + (#id != null ? #id.toString() : 'null')"),
            @CacheEvict(value = "employees", key = "'employee:code:' + #result.employeeCode", condition = "#result != null"),
            @CacheEvict(value = "employees", key = "'employee:user:' + (#result != null && #result.userId != null ? #result.userId.toString() : 'null')", condition = "#result != null && #result.userId != null"),
            @CacheEvict(value = "employees", allEntries = true) // Evict list cache
    })
    public EmployeeResponse updateEmployeeStatusInternal(Long id, UpdateEmployeeStatusRequest request) {
        log.info("Internal request - updating status for employee {} to {} (note: {})",
                id, request.getStatus(), request.getNote());

        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new EmployeeNotFoundException("Employee not found with id: " + id));

        if (employee.isDeleted()) {
            throw new RuntimeException("Cannot update deleted employee");
        }

        employee.setStatus(request.getStatus());
        employee = employeeRepository.save(employee);

        log.info("Employee {} status updated to {}", id, request.getStatus());
        return mapToResponse(employee);
    }

    /**
     * Thăng chức nhân viên và (nếu cần) cấp tài khoản hệ thống.
     */
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "employees", key = "'employee:' + (#id != null ? #id.toString() : 'null')"),
            @CacheEvict(value = "employees", key = "'employee:code:' + #result.employee.employeeCode", condition = "#result != null && #result.employee != null"),
            @CacheEvict(value = "employees", key = "'employee:user:' + (#result != null && #result.employee != null && #result.employee.userId != null ? #result.employee.userId.toString() : 'null')", condition = "#result != null && #result.employee != null && #result.employee.userId != null"),
            @CacheEvict(value = "employees", allEntries = true) // Evict list cache
    })
    public PromoteEmployeeResponse promoteEmployee(Long id, PromoteEmployeeRequest request) {
        log.info("Promoting employee {} with request {}", id, request);

        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new EmployeeNotFoundException("Employee not found with id: " + id));

        if (employee.isDeleted()) {
            throw new RuntimeException("Cannot promote deleted employee");
        }

        if (request.getNewPositionId() == null) {
            throw new RuntimeException("New position id is required to promote employee");
        }

        Long targetDepartmentId = request.getNewDepartmentId() != null
                ? request.getNewDepartmentId()
                : employee.getDepartmentId();

        Long targetPositionId = request.getNewPositionId();

        String[] denormalizedData = syncDenormalizedData(targetDepartmentId, targetPositionId);
        employee.setDepartmentId(targetDepartmentId);
        employee.setDepartmentName(denormalizedData[0]);

        employee.setPositionId(targetPositionId);
        employee.setPositionTitle(denormalizedData[1]);
        employee.setPositionCode(denormalizedData[2]);
        employee.setPositionTitleUpdatedAt(LocalDateTime.now());

        if (request.getNewManagerId() != null) {
            employee.setManagerId(request.getNewManagerId());
        }

        boolean shouldProvisionAccount = request.getProvisionSystemAccount() == null
                || Boolean.TRUE.equals(request.getProvisionSystemAccount());

        CreateUserResponse userResponse = null;
        Set<String> provisionedRoles = null;

        if (shouldProvisionAccount && employee.getUserId() == null) {
            provisionedRoles = resolveRoles(request.getRoles());
            CreateUserRequest createUserRequest = CreateUserRequest.builder()
                    .email(employee.getEmail())
                    .firstName(employee.getFirstName())
                    .lastName(employee.getLastName())
                    .phoneNumber(employee.getPhone())
                    .roles(provisionedRoles)
                    .build();

            log.info("Provisioning auth account for promoted employee {}", employee.getEmail());
            userResponse = authServiceClient.createUser(createUserRequest);

            if (userResponse == null || userResponse.getUserId() == null) {
                throw new RuntimeException("Không thể cấp tài khoản đăng nhập cho nhân viên.");
            }

            employee.setUserId(userResponse.getUserId());
        } else if (employee.getUserId() != null && shouldProvisionAccount) {
            log.info("Employee {} already has userId {}, skip provisioning.", employee.getEmail(),
                    employee.getUserId());
        } else {
            log.info("Provisioning flag disabled, skip creating auth account for {}", employee.getEmail());
        }

        employee = employeeRepository.save(employee);

        // Tự động cập nhật salary nếu position thay đổi
        if (request.getNewPositionId() != null) {
            try {
                // Lấy baseSalary từ position mới
                var newPositionResponse = departmentServiceClient.getPositionById(request.getNewPositionId());

                if (newPositionResponse != null && newPositionResponse.getBaseSalary() != null) {
                    // Tính effectiveDate = ngày đầu tháng sau (phù hợp với chu kỳ tính lương hàng
                    // tháng)
                    LocalDate nextMonthStart = LocalDate.now()
                            .plusMonths(1)
                            .withDayOfMonth(1);

                    log.info(
                            "Auto-updating salary on promotion for employee {} with newBaseSalary: {} and effectiveDate: {}",
                            employee.getId(), newPositionResponse.getBaseSalary(), nextMonthStart);

                    // Gọi payroll service để update salary
                    boolean salaryUpdated = payrollServiceClient.updateSalaryOnPromotion(
                            employee.getId(),
                            newPositionResponse.getBaseSalary(),
                            nextMonthStart);

                    if (salaryUpdated) {
                        log.info("Salary updated successfully for promoted employee: {}", employee.getId());
                    } else {
                        log.debug("BaseSalary unchanged or no salary update needed for promoted employee: {}",
                                employee.getId());
                    }
                } else {
                    log.warn(
                            "Position {} not found or has no baseSalary, skipping salary update for promoted employee: {}",
                            request.getNewPositionId(), employee.getId());
                }
            } catch (Exception e) {
                log.error("Error updating salary for promoted employee {}: {}",
                        employee.getId(), e.getMessage(), e);
                // Không throw - thăng chức vẫn thành công, salary có thể cập nhật sau
            }
        }

        if (userResponse != null && userResponse.getPasswordResetLink() != null) {
            try {
                emailService.sendWelcomeEmailWithResetLink(
                        employee.getEmail(),
                        employee.getFirstName(),
                        employee.getLastName(),
                        userResponse.getUsername(),
                        userResponse.getPasswordResetLink());
            } catch (Exception e) {
                log.error("Failed to send welcome email after promotion for employee {}", employee.getEmail(), e);
            }
        }

        return PromoteEmployeeResponse.builder()
                .employee(mapToResponse(employee))
                .accountCreated(userResponse != null)
                .username(userResponse != null ? userResponse.getUsername() : null)
                .passwordResetLink(userResponse != null ? userResponse.getPasswordResetLink() : null)
                .assignedRoles(provisionedRoles)
                .build();
    }

    /**
     * Tìm employee ID theo email (dùng cho internal service calls)
     * 
     * @param email Email address
     * @return Employee ID hoặc null nếu không tìm thấy
     */
    @Cacheable(value = "employees", key = "'employee:email:' + (#email != null ? #email.toLowerCase() : 'null')", unless = "#result == null || #email == null")
    public Long getEmployeeIdByEmail(String email) {
        if (email == null || email.isEmpty()) {
            return null;
        }

        return employeeRepository.findByEmail(email)
                .map(Employee::getId)
                .orElse(null);
    }

    /**
     * Lấy thông tin nhân viên theo ID
     * Tự động sync lại denormalized data (departmentName, positionTitle) nếu cần
     * Note: Method có thể modify data (sync), nên không dùng readOnly
     */
    @Transactional
    @Cacheable(value = "employees", key = "'employee:' + (#id != null ? #id.toString() : 'null')", unless = "#result == null || #id == null")
    public EmployeeResponse getEmployeeById(Long id) {
        log.debug("Getting employee by id: {}", id);
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new EmployeeNotFoundException("Employee not found with id: " + id));

        if (employee.isDeleted()) {
            throw new RuntimeException("Employee has been deleted");
        }

        // Sync lại denormalized data nếu thiếu (non-blocking, có fallback)
        boolean needsSync = (employee.getPositionId() != null &&
                (employee.getPositionTitle() == null || employee.getPositionTitle().isEmpty())) ||
                (employee.getDepartmentId() != null &&
                        (employee.getDepartmentName() == null || employee.getDepartmentName().isEmpty()));

        if (needsSync) {
            log.info("Employee {} needs sync - positionId: {}, positionTitle: {}, departmentId: {}, departmentName: {}",
                    id, employee.getPositionId(), employee.getPositionTitle(),
                    employee.getDepartmentId(), employee.getDepartmentName());
            try {
                String[] denormalizedData = syncDenormalizedData(employee.getDepartmentId(), employee.getPositionId());
                log.debug("Sync result for employee {} - departmentName: {}, positionTitle: {}, positionCode: {}",
                        id, denormalizedData[0], denormalizedData[1], denormalizedData[2]);
                boolean updated = false;
                if (denormalizedData[0] != null
                        && (employee.getDepartmentName() == null || employee.getDepartmentName().isEmpty())) {
                    employee.setDepartmentName(denormalizedData[0]);
                    updated = true;
                }
                if (denormalizedData[1] != null
                        && (employee.getPositionTitle() == null || employee.getPositionTitle().isEmpty())) {
                    employee.setPositionTitle(denormalizedData[1]);
                    employee.setPositionTitleUpdatedAt(LocalDateTime.now());
                    updated = true;
                    log.info("Updated positionTitle for employee {}: {}", id, denormalizedData[1]);
                } else if (employee.getPositionId() != null && denormalizedData[1] == null) {
                    log.warn(
                            "Failed to get positionTitle for employee {} with positionId: {} - position may not exist in department-service",
                            id, employee.getPositionId());
                }
                if (denormalizedData[2] != null
                        && (employee.getPositionCode() == null || employee.getPositionCode().isEmpty())) {
                    employee.setPositionCode(denormalizedData[2]);
                    updated = true;
                }
                // Lưu lại vào DB nếu có thay đổi
                if (updated) {
                    employeeRepository.save(employee);
                    log.info("Synced and saved denormalized data for employee {}", id);
                } else {
                    log.warn("Sync attempted but no data was updated for employee {}", id);
                }
            } catch (Exception e) {
                log.error("Failed to sync denormalized data for employee {}: {}", id, e.getMessage(), e);
                // Continue với dữ liệu hiện có
            }
        } else {
            log.debug(
                    "Employee {} does not need sync - positionId: {}, positionTitle: {}, departmentId: {}, departmentName: {}",
                    id, employee.getPositionId(), employee.getPositionTitle(),
                    employee.getDepartmentId(), employee.getDepartmentName());
        }

        EmployeeResponse response = mapToResponse(employee);
        log.debug("Mapped response: id={}, employeeCode={}", response.getId(), response.getEmployeeCode());

        // Verify response ID matches requested ID - CRITICAL VALIDATION
        if (!response.getId().equals(id)) {
            log.error(
                    "CRITICAL CACHE BUG: Response ID {} does not match requested ID {}! This indicates cache corruption.",
                    response.getId(), id);
            log.error("Clearing cache for key 'employee:{}' and returning fresh data from database", id);
            // Force clear cache for this specific key
            if (cacheManager != null) {
                var cache = cacheManager.getCache("employees");
                if (cache != null) {
                    cache.evict("employee:" + id.toString());
                }
            }
            // Return fresh data directly from database (bypass cache)
            return mapToResponse(employee);
        }

        return response;
    }

    /**
     * Lấy thông tin nhân viên theo employee code
     */
    @Transactional(readOnly = true)
    @Cacheable(value = "employees", key = "'employee:code:' + (#employeeCode != null ? #employeeCode : 'null')", unless = "#result == null || #employeeCode == null")
    public EmployeeResponse getEmployeeByCode(String employeeCode) {
        Employee employee = employeeRepository.findByEmployeeCode(employeeCode)
                .orElseThrow(() -> new EmployeeNotFoundException("Employee not found with code: " + employeeCode));

        if (employee.isDeleted()) {
            throw new RuntimeException("Employee has been deleted");
        }

        return mapToResponse(employee);
    }

    /**
     * Tìm kiếm nhân viên
     */
    @Transactional(readOnly = true)
    public EmployeeListResponse searchEmployees(String keyword, Integer page, Integer size, String sortBy,
            String sortDirection) {
        Pageable pageable = createPageable(page, size, sortBy, sortDirection);

        Page<Employee> employeePage;
        if (keyword != null && !keyword.trim().isEmpty()) {
            employeePage = employeeRepository.searchEmployees(keyword, pageable);
        } else {
            employeePage = employeeRepository.findAllActive(pageable);
        }

        return EmployeeListResponse.builder()
                .employees(employeePage.getContent().stream()
                        .map(this::mapToResponse)
                        .toList())
                .currentPage(employeePage.getNumber())
                .totalPages(employeePage.getTotalPages())
                .totalElements(employeePage.getTotalElements())
                .pageSize(employeePage.getSize())
                .build();
    }

    /**
     * Xóa nhân viên (soft delete)
     */
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "employees", key = "'employee:' + (#id != null ? #id.toString() : 'null')"),
            @CacheEvict(value = "employees", allEntries = true) // Evict list cache
    })
    public void deleteEmployee(Long id) {
        log.info("Deleting employee: {}", id);

        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new EmployeeNotFoundException("Employee not found with id: " + id));

        if (employee.isDeleted()) {
            throw new RuntimeException("Employee already deleted");
        }

        employee.softDelete();
        employee.setTerminationDate(LocalDate.now());
        employee.setStatus(EmployeeStatus.TERMINATED);
        employeeRepository.save(employee);

        log.info("Employee deleted successfully: {}", employee.getEmployeeCode());
    }

    /**
     * Kích hoạt nhân viên
     */
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "employees", key = "'employee:' + (#id != null ? #id.toString() : 'null')"),
            @CacheEvict(value = "employees", key = "'employee:code:' + #result.employeeCode", condition = "#result != null"),
            @CacheEvict(value = "employees", key = "'employee:user:' + (#result != null && #result.userId != null ? #result.userId.toString() : 'null')", condition = "#result != null && #result.userId != null"),
            @CacheEvict(value = "employees", allEntries = true) // Evict list cache
    })
    public EmployeeResponse activateEmployee(Long id) {
        log.info("Activating employee: {}", id);

        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new EmployeeNotFoundException("Employee not found with id: " + id));

        if (employee.isDeleted()) {
            throw new RuntimeException("Cannot activate deleted employee");
        }

        employee.setStatus(EmployeeStatus.ACTIVE);
        employee = employeeRepository.save(employee);

        log.info("Employee activated successfully: {}", employee.getEmployeeCode());
        return mapToResponse(employee);
    }

    /**
     * Vô hiệu hóa nhân viên
     */
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "employees", key = "'employee:' + (#id != null ? #id.toString() : 'null')"),
            @CacheEvict(value = "employees", key = "'employee:code:' + #result.employeeCode", condition = "#result != null"),
            @CacheEvict(value = "employees", key = "'employee:user:' + (#result != null && #result.userId != null ? #result.userId.toString() : 'null')", condition = "#result != null && #result.userId != null"),
            @CacheEvict(value = "employees", allEntries = true) // Evict list cache
    })
    public EmployeeResponse deactivateEmployee(Long id) {
        log.info("Deactivating employee: {}", id);

        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new EmployeeNotFoundException("Employee not found with id: " + id));

        if (employee.isDeleted()) {
            throw new RuntimeException("Cannot deactivate deleted employee");
        }

        employee.setStatus(EmployeeStatus.INACTIVE);
        employee = employeeRepository.save(employee);

        log.info("Employee deactivated successfully: {}", employee.getEmployeeCode());
        return mapToResponse(employee);
    }

    /**
     * Lấy thông tin nhân viên hiện tại (từ userId trong JWT token)
     */
    @Transactional(readOnly = true)
    @Cacheable(value = "employees", key = "'employee:user:' + (#userId != null ? #userId.toString() : 'null')", unless = "#result == null || #userId == null")
    public EmployeeResponse getCurrentEmployee(Long userId) {
        log.info("Getting current employee for userId: {}", userId);

        Employee employee = employeeRepository.findByUserId(userId)
                .orElseThrow(() -> new EmployeeNotFoundException("Employee not found with userId: " + userId));

        if (employee.isDeleted()) {
            throw new RuntimeException("Employee has been deleted");
        }

        return mapToResponse(employee);
    }

    /**
     * Upload avatar cho nhân viên
     */
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "employees", key = "'employee:' + (#id != null ? #id.toString() : 'null')"),
            @CacheEvict(value = "employees", key = "'employee:code:' + #result.employeeCode", condition = "#result != null"),
            @CacheEvict(value = "employees", key = "'employee:user:' + #result.userId", condition = "#result != null && #result.userId != null")
    })
    public EmployeeResponse uploadAvatar(Long id, String avatarPath) {
        log.info("Uploading avatar for employee: {}", id);

        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new EmployeeNotFoundException("Employee not found with id: " + id));

        if (employee.isDeleted()) {
            throw new RuntimeException("Cannot upload avatar for deleted employee");
        }

        // Xóa avatar cũ nếu có
        if (employee.getAvatarUrl() != null && !employee.getAvatarUrl().isEmpty()) {
            try {
                fileStorageService.deleteFile(employee.getAvatarUrl());
            } catch (IOException e) {
                log.warn("Failed to delete old avatar: {}", employee.getAvatarUrl(), e);
            }
        }

        employee.setAvatarUrl(avatarPath);
        employee = employeeRepository.save(employee);

        log.info("Avatar uploaded successfully for employee: {}", employee.getEmployeeCode());
        return mapToResponse(employee);
    }

    /**
     * Xóa avatar của nhân viên
     */
    @Transactional
    @Caching(evict = {
            @CacheEvict(value = "employees", key = "'employee:' + (#id != null ? #id.toString() : 'null')"),
            @CacheEvict(value = "employees", key = "'employee:code:' + #result.employeeCode", condition = "#result != null"),
            @CacheEvict(value = "employees", key = "'employee:user:' + #result.userId", condition = "#result != null && #result.userId != null")
    })
    public EmployeeResponse deleteAvatar(Long id) {
        log.info("Deleting avatar for employee: {}", id);

        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new EmployeeNotFoundException("Employee not found with id: " + id));

        if (employee.isDeleted()) {
            throw new RuntimeException("Cannot delete avatar for deleted employee");
        }

        // Xóa file
        if (employee.getAvatarUrl() != null && !employee.getAvatarUrl().isEmpty()) {
            try {
                fileStorageService.deleteFile(employee.getAvatarUrl());
            } catch (IOException e) {
                log.warn("Failed to delete avatar file: {}", employee.getAvatarUrl(), e);
            }
        }

        employee.setAvatarUrl(null);
        employee = employeeRepository.save(employee);

        log.info("Avatar deleted successfully for employee: {}", employee.getEmployeeCode());
        return mapToResponse(employee);
    }

    /**
     * Lấy danh sách nhân viên theo phòng ban
     */
    @Transactional(readOnly = true)
    public EmployeeListResponse getEmployeesByDepartment(Long departmentId, Integer page, Integer size) {
        Pageable pageable = PageRequest.of(page != null ? page : 0, size != null ? size : 20);

        // Note: This is a simplified version. For proper pagination, need to add query
        // to repository
        var employees = employeeRepository.findByDepartmentId(departmentId);

        return EmployeeListResponse.builder()
                .employees(employees.stream()
                        .map(this::mapToResponse)
                        .toList())
                .currentPage(0)
                .totalPages(1)
                .totalElements((long) employees.size())
                .pageSize(employees.size())
                .build();
    }

    /**
     * Generate employee code
     */
    private String generateEmployeeCode(String firstName, String lastName) {
        String prefix = (firstName.substring(0, 1) + lastName.substring(0, 1)).toUpperCase();
        String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return prefix + "-" + suffix;
    }

    /**
     * Map Employee entity to EmployeeResponse
     */
    private EmployeeResponse mapToResponse(Employee employee) {
        return EmployeeResponse.builder()
                .id(employee.getId())
                .employeeCode(employee.getEmployeeCode())
                .firstName(employee.getFirstName())
                .lastName(employee.getLastName())
                .fullName(employee.getFullName())
                .email(employee.getEmail())
                .phone(employee.getPhone())
                .address(employee.getAddress())
                .birthDate(employee.getBirthDate())
                .nationalId(employee.getNationalId())
                .gender(employee.getGender())
                .maritalStatus(employee.getMaritalStatus())
                .hireDate(employee.getHireDate())
                .terminationDate(employee.getTerminationDate())
                .status(employee.getStatus())
                .avatarUrl(fileStorageService.getFileUrl(employee.getAvatarUrl()))
                .emergencyContact(employee.getEmergencyContact())
                .emergencyPhone(employee.getEmergencyPhone())
                .userId(employee.getUserId())
                .departmentId(employee.getDepartmentId())
                .positionId(employee.getPositionId())
                .managerId(employee.getManagerId())
                .workShiftId(employee.getWorkShiftId())
                .departmentName(employee.getDepartmentName())
                .positionTitle(employee.getPositionTitle())
                .positionCode(employee.getPositionCode())
                .salesTarget(employee.getSalesTarget())
                .currentSales(employee.getCurrentSales())
                .attendanceRate(employee.getAttendanceRate())
                .customerSatisfactionScore(employee.getCustomerSatisfactionScore())
                .kpiRating(employee.getKpiRating())
                .kpiUpdatedAt(employee.getKpiUpdatedAt())
                // CV/Resume fields
                .educationLevel(employee.getEducationLevel())
                .educationMajor(employee.getEducationMajor())
                .educationSchool(employee.getEducationSchool())
                .educationGraduationYear(employee.getEducationGraduationYear())
                .yearsOfExperience(employee.getYearsOfExperience())
                .previousExperience(employee.getPreviousExperience())
                .skills(employee.getSkills())
                .languages(employee.getLanguages())
                .certifications(employee.getCertifications())
                .bio(employee.getBio())
                .linkedinUrl(employee.getLinkedinUrl())
                .portfolioUrl(employee.getPortfolioUrl())
                .createdAt(employee.getCreatedAt())
                .updatedAt(employee.getUpdatedAt())
                .build();
    }

    /**
     * Sync denormalized data từ department-service
     * Returns array: [departmentName, positionTitle, positionCode]
     * Nếu department-service down, trả về null values (không throw exception)
     */
    private String[] syncDenormalizedData(Long departmentId, Long positionId) {
        String departmentName = null;
        String positionTitle = null;
        String positionCode = null;

        try {
            // Lấy department info
            if (departmentId != null) {
                log.debug("Syncing department data for departmentId: {}", departmentId);
                var departmentResponse = departmentServiceClient.getDepartmentById(departmentId);
                if (departmentResponse != null) {
                    departmentName = departmentResponse.getName();
                    log.debug("Department synced successfully: {}", departmentName);
                } else {
                    log.warn("Department response is null for departmentId: {}", departmentId);
                }
            } else {
                log.debug("departmentId is null, skipping department sync");
            }

            // Lấy position info
            if (positionId != null) {
                log.debug("Syncing position data for positionId: {}", positionId);
                var positionResponse = departmentServiceClient.getPositionById(positionId);
                if (positionResponse != null) {
                    positionTitle = positionResponse.getTitle();
                    positionCode = positionResponse.getCode();
                    log.debug("Position synced successfully: title={}, code={}", positionTitle, positionCode);
                } else {
                    log.warn(
                            "Position response is null for positionId: {}. Position may not exist in department-service",
                            positionId);
                }
            } else {
                log.debug("positionId is null, skipping position sync");
            }

            log.info("Synced denormalized data: department={}, position={}", departmentName, positionTitle);
        } catch (Exception e) {
            log.error("Failed to sync denormalized data from department-service (service may be down): {}",
                    e.getMessage(), e);
            // Return null values - employee service vẫn hoạt động độc lập
        }

        return new String[] { departmentName, positionTitle, positionCode };
    }

    private Set<String> resolveRoles(Set<String> requestedRoles) {
        if (requestedRoles == null || requestedRoles.isEmpty()) {
            Set<String> defaults = new LinkedHashSet<>();
            defaults.add("MANAGER");
            return defaults;
        }

        Set<String> roles = new LinkedHashSet<>();
        requestedRoles.stream()
                .filter(role -> role != null && !role.trim().isEmpty())
                .map(role -> role.trim().toUpperCase())
                .forEach(roles::add);

        if (roles.isEmpty()) {
            roles.add("MANAGER");
        }
        return roles;
    }

    /**
     * Create Pageable object
     */
    private Pageable createPageable(Integer page, Integer size, String sortBy, String sortDirection) {
        int pageNumber = page != null && page >= 0 ? page : 0;
        int pageSize = size != null && size > 0 ? size : 20;
        String sortField = sortBy != null ? sortBy : "createdAt";
        Sort.Direction direction = "ASC".equalsIgnoreCase(sortDirection)
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;

        return PageRequest.of(pageNumber, pageSize, Sort.by(direction, sortField));
    }
}
