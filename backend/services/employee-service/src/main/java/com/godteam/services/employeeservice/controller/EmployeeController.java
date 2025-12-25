package com.godteam.services.employeeservice.controller;

import com.godteam.services.employeeservice.dto.request.CreateDocumentRequest;
import com.godteam.services.employeeservice.dto.request.CreateEmployeeRequest;
import com.godteam.services.employeeservice.dto.request.PromoteEmployeeRequest;
import com.godteam.services.employeeservice.dto.request.UpdateEmployeeRequest;
import com.godteam.services.employeeservice.dto.request.UpdateEmployeeStatusRequest;
import com.godteam.services.employeeservice.dto.request.UpdateKPIRequest;
import com.godteam.services.employeeservice.dto.response.ApiResponse;
import com.godteam.services.employeeservice.dto.response.CVParseResult;
import com.godteam.services.employeeservice.dto.response.DocumentResponse;
import com.godteam.services.employeeservice.dto.response.EmployeeListResponse;
import com.godteam.services.employeeservice.dto.response.EmployeeResponse;
import com.godteam.services.employeeservice.dto.response.KPIDataResponse;
import com.godteam.services.employeeservice.dto.response.PromoteEmployeeResponse;
import com.godteam.services.employeeservice.client.AuditServiceClient;
import com.godteam.services.employeeservice.service.CVParsingService;
import com.godteam.services.employeeservice.service.DocumentService;
import com.godteam.services.employeeservice.service.KPIService;
import com.godteam.services.employeeservice.service.EmployeeService;
import com.godteam.services.employeeservice.service.FileStorageService;
import com.godteam.services.employeeservice.util.JwtUtil;
import com.godteam.services.employeeservice.util.RequestIdGenerator;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.multipart.MultipartFile;
import lombok.RequiredArgsConstructor;

import java.io.IOException;
import java.util.Base64;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * REST Controller cho Employee endpoints
 * Tất cả responses đều trả về format chuẩn ApiResponse
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Slf4j
@RestController
@RequestMapping("/employees")
@RequiredArgsConstructor
public class EmployeeController {

        private final EmployeeService employeeService;
        private final KPIService kpiService;
        private final JwtUtil jwtUtil;
        private final FileStorageService fileStorageService;
        private final DocumentService documentService;
        private final CVParsingService cvParsingService;
        private final AuditServiceClient auditServiceClient;
        private final com.godteam.services.employeeservice.service.EventPublisherService eventPublisherService;

        /**
         * Lấy danh sách nhân viên (có phân trang)
         * GET /employees?page=0&size=20
         * Quyền: ADMIN, HR, MANAGER
         */
        @GetMapping
        @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER')")
        public ResponseEntity<ApiResponse<EmployeeListResponse>> getAllEmployees(
                        @RequestParam(value = "page", defaultValue = "0") Integer page,
                        @RequestParam(value = "size", defaultValue = "20") Integer size,
                        @RequestParam(value = "sortBy", defaultValue = "createdAt") String sortBy,
                        @RequestParam(value = "sortDirection", defaultValue = "DESC") String sortDirection,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Getting all employees - page: {}, size: {}", requestId, page, size);

                EmployeeListResponse response = employeeService.searchEmployees(null, page, size, sortBy,
                                sortDirection);
                ApiResponse<EmployeeListResponse> apiResponse = ApiResponse.success(
                                response,
                                "Employees retrieved successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Tạo nhân viên mới
         * POST /employees
         * Quyền: ADMIN, HR
         */
        @PostMapping
        @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
        public ResponseEntity<ApiResponse<EmployeeResponse>> createEmployee(
                        @Valid @RequestBody CreateEmployeeRequest request,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Creating new employee: {}", requestId, request.getEmail());

                EmployeeResponse response = employeeService.createEmployee(request);
                ApiResponse<EmployeeResponse> apiResponse = ApiResponse.success(
                                response,
                                "Employee created successfully",
                                HttpStatus.CREATED.value());
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                // Publish events for notification and audit
                try {
                        String authHeader = httpRequest.getHeader("Authorization");
                        Long userId = null;
                        String username = "System";
                        if (authHeader != null && authHeader.startsWith("Bearer ")) {
                                String token = authHeader.substring(7);
                                userId = jwtUtil.getUserIdFromToken(token);
                                username = jwtUtil.getUsernameFromToken(token);
                        }
                        String ipAddress = getClientIpAddress(httpRequest);
                        String userAgent = httpRequest.getHeader("User-Agent");

                        // Publish audit log event
                        com.godteam.services.employeeservice.event.AuditLogEvent auditEvent = com.godteam.services.employeeservice.event.AuditLogEvent
                                        .builder()
                                        .action("CREATE_EMPLOYEE")
                                        .entity("Employee")
                                        .entityId(response.getId())
                                        .userId(userId)
                                        .username(username != null ? username : "System")
                                        .details(String.format("Created employee: %s (%s)",
                                                        response.getFullName(), response.getEmail()))
                                        .requestId(requestId)
                                        .ipAddress(ipAddress)
                                        .userAgent(userAgent)
                                        .build();
                        eventPublisherService.publishAuditLog(auditEvent);

                        // Publish notification event
                        com.godteam.services.employeeservice.event.EmployeeCreatedEvent notificationEvent = com.godteam.services.employeeservice.event.EmployeeCreatedEvent
                                        .builder()
                                        .employeeId(response.getId())
                                        .employeeCode(response.getEmployeeCode())
                                        .fullName(response.getFullName())
                                        .email(response.getEmail())
                                        .departmentId(response.getDepartmentId())
                                        .departmentName(response.getDepartmentName())
                                        .positionId(response.getPositionId())
                                        .positionName(response.getPositionTitle())
                                        .createdBy(userId)
                                        .build();
                        eventPublisherService.publishEmployeeCreated(notificationEvent);
                } catch (Exception e) {
                        log.warn("Failed to publish events: {}", e.getMessage());
                }

                return ResponseEntity.status(HttpStatus.CREATED).body(apiResponse);
        }

        /**
         * Cập nhật thông tin nhân viên
         * PUT /employees/{id}
         * Quyền: ADMIN, HR
         */
        @PutMapping("/{id}")
        @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
        public ResponseEntity<ApiResponse<EmployeeResponse>> updateEmployee(
                        @PathVariable("id") Long id,
                        @Valid @RequestBody UpdateEmployeeRequest request,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Updating employee: {}", requestId, id);

                EmployeeResponse response = employeeService.updateEmployee(id, request);
                ApiResponse<EmployeeResponse> apiResponse = ApiResponse.success(
                                response,
                                "Employee updated successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                // Create audit log
                try {
                        String authHeader = httpRequest.getHeader("Authorization");
                        Long userId = null;
                        String username = "System";
                        if (authHeader != null && authHeader.startsWith("Bearer ")) {
                                String token = authHeader.substring(7);
                                userId = jwtUtil.getUserIdFromToken(token);
                                username = jwtUtil.getUsernameFromToken(token);
                        }
                        String ipAddress = getClientIpAddress(httpRequest);
                        String userAgent = httpRequest.getHeader("User-Agent");
                        auditServiceClient.createAuditLog(
                                        "UPDATE_EMPLOYEE",
                                        "Employee",
                                        response.getId(),
                                        userId,
                                        username != null ? username : "System",
                                        String.format("Updated employee: %s (%s)", response.getFullName(),
                                                        response.getEmail()),
                                        requestId,
                                        ipAddress,
                                        userAgent);
                } catch (Exception e) {
                        log.warn("Failed to create audit log: {}", e.getMessage());
                }

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Thăng chức nhân viên và cấp tài khoản truy cập hệ thống.
         * POST /employees/{id}/promote
         * Quyền: ADMIN, HR
         */
        @PostMapping("/{id}/promote")
        @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
        public ResponseEntity<ApiResponse<PromoteEmployeeResponse>> promoteEmployee(
                        @PathVariable("id") Long id,
                        @Valid @RequestBody PromoteEmployeeRequest request,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Promoting employee: {}", requestId, id);

                PromoteEmployeeResponse response = employeeService.promoteEmployee(id, request);
                ApiResponse<PromoteEmployeeResponse> apiResponse = ApiResponse.success(
                                response,
                                "Employee promoted successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Internal endpoint: Lấy thông tin nhân viên theo ID (không cần authentication)
         * GET /employees/internal/{id}
         * Dùng cho service-to-service calls (ví dụ: Attendance Service)
         * Note: URL sẽ là /employees/internal/{id} vì controller
         * có @RequestMapping("/employees")
         */
        @GetMapping("/internal/{id}")
        public ResponseEntity<ApiResponse<EmployeeResponse>> getEmployeeByIdInternal(
                        @PathVariable("id") Long id,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.debug("[RequestId: {}] Internal call - Getting employee by id: {}", requestId, id);

                EmployeeResponse response = employeeService.getEmployeeById(id);
                ApiResponse<EmployeeResponse> apiResponse = ApiResponse.success(
                                response,
                                "Employee retrieved successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Internal endpoint: Tìm employee ID theo email (không cần authentication)
         * GET /employees/internal/search-by-email?email=xxx@example.com
         * Dùng cho service-to-service calls (ví dụ: Notification Service)
         */
        @GetMapping("/internal/search-by-email")
        public ResponseEntity<ApiResponse<Long>> getEmployeeIdByEmailInternal(
                        @RequestParam("email") String email,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.debug("[RequestId: {}] Internal call - Searching employee by email: {}", requestId, email);

                Long employeeId = employeeService.getEmployeeIdByEmail(email);

                if (employeeId == null) {
                        ApiResponse<Long> apiResponse = ApiResponse.error(
                                        "Employee not found with email: " + email,
                                        HttpStatus.NOT_FOUND.value());
                        apiResponse.setRequestId(requestId);
                        apiResponse.setPath(httpRequest.getRequestURI());
                        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(apiResponse);
                }

                ApiResponse<Long> apiResponse = ApiResponse.success(
                                employeeId,
                                "Employee ID retrieved successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Internal endpoint: Cập nhật trạng thái nhân viên (dành cho service khác)
         * PATCH /employees/internal/{id}/status
         */
        @PatchMapping("/internal/{id}/status")
        public ResponseEntity<ApiResponse<EmployeeResponse>> updateEmployeeStatusInternal(
                        @PathVariable("id") Long id,
                        @Valid @RequestBody UpdateEmployeeStatusRequest request,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.debug("[RequestId: {}] Internal call - Updating employee status: {} -> {}", requestId, id,
                                request.getStatus());

                EmployeeResponse response = employeeService.updateEmployeeStatusInternal(id, request);
                ApiResponse<EmployeeResponse> apiResponse = ApiResponse.success(
                                response,
                                "Employee status updated successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Lấy thông tin nhân viên theo ID
         * GET /employees/{id}
         * Quyền: ADMIN, HR, MANAGER, EMPLOYEE (EMPLOYEE chỉ xem được của mình - check ở
         * service layer)
         */
        @GetMapping("/{id}")
        @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER', 'EMPLOYEE')")
        public ResponseEntity<ApiResponse<EmployeeResponse>> getEmployeeById(
                        @PathVariable("id") Long id,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Getting employee by id: {}", requestId, id);

                EmployeeResponse response = employeeService.getEmployeeById(id);
                ApiResponse<EmployeeResponse> apiResponse = ApiResponse.success(
                                response,
                                "Employee retrieved successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Lấy thông tin nhân viên theo employee code
         * GET /employees/code/{code}
         * Quyền: ADMIN, HR, MANAGER, EMPLOYEE (EMPLOYEE chỉ xem được của mình - check ở
         * service layer)
         */
        @GetMapping("/code/{code}")
        @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER', 'EMPLOYEE')")
        public ResponseEntity<ApiResponse<EmployeeResponse>> getEmployeeByCode(
                        @PathVariable("code") String code,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Getting employee by code: {}", requestId, code);

                EmployeeResponse response = employeeService.getEmployeeByCode(code);
                ApiResponse<EmployeeResponse> apiResponse = ApiResponse.success(
                                response,
                                "Employee retrieved successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Tìm kiếm nhân viên
         * GET /employees/search
         * Quyền: ADMIN, HR, MANAGER (EMPLOYEE có thể search nhưng chỉ thấy mình - check
         * ở service layer)
         */
        @GetMapping("/search")
        @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER', 'EMPLOYEE')")
        public ResponseEntity<ApiResponse<EmployeeListResponse>> searchEmployees(
                        @RequestParam(value = "keyword", required = false) String keyword,
                        @RequestParam(value = "page", defaultValue = "0") Integer page,
                        @RequestParam(value = "size", defaultValue = "20") Integer size,
                        @RequestParam(value = "sortBy", defaultValue = "createdAt") String sortBy,
                        @RequestParam(value = "sortDirection", defaultValue = "DESC") String sortDirection,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Searching employees with keyword: {}", requestId, keyword);

                EmployeeListResponse response = employeeService.searchEmployees(keyword, page, size, sortBy,
                                sortDirection);
                ApiResponse<EmployeeListResponse> apiResponse = ApiResponse.success(
                                response,
                                "Employees retrieved successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Lấy danh sách nhân viên theo phòng ban
         * GET /employees/department/{departmentId}
         * Quyền: ADMIN, HR, MANAGER (MANAGER chỉ xem được department của mình - check ở
         * service layer)
         */
        @GetMapping("/department/{departmentId}")
        @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER')")
        public ResponseEntity<ApiResponse<EmployeeListResponse>> getEmployeesByDepartment(
                        @PathVariable("departmentId") Long departmentId,
                        @RequestParam(value = "page", defaultValue = "0") Integer page,
                        @RequestParam(value = "size", defaultValue = "20") Integer size,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Getting employees by department: {}", requestId, departmentId);

                EmployeeListResponse response = employeeService.getEmployeesByDepartment(departmentId, page, size);
                ApiResponse<EmployeeListResponse> apiResponse = ApiResponse.success(
                                response,
                                "Employees retrieved successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Xóa nhân viên (soft delete)
         * DELETE /employees/{id}
         * Quyền: ADMIN, HR
         */
        @DeleteMapping("/{id}")
        @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
        public ResponseEntity<ApiResponse<Object>> deleteEmployee(
                        @PathVariable("id") Long id,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Deleting employee: {}", requestId, id);

                employeeService.deleteEmployee(id);
                ApiResponse<Object> apiResponse = ApiResponse.success(
                                null,
                                "Employee deleted successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Kích hoạt nhân viên
         * POST /employees/{id}/activate (cũng hỗ trợ PATCH)
         * Quyền: ADMIN, HR
         */
        @PostMapping("/{id}/activate")
        @PatchMapping("/{id}/activate")
        @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
        public ResponseEntity<ApiResponse<EmployeeResponse>> activateEmployee(
                        @PathVariable("id") Long id,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Activating employee: {}", requestId, id);

                EmployeeResponse response = employeeService.activateEmployee(id);
                ApiResponse<EmployeeResponse> apiResponse = ApiResponse.success(
                                response,
                                "Employee activated successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Vô hiệu hóa nhân viên
         * POST /employees/{id}/deactivate (cũng hỗ trợ PATCH)
         * Quyền: ADMIN, HR
         */
        @PostMapping("/{id}/deactivate")
        @PatchMapping("/{id}/deactivate")
        @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
        public ResponseEntity<ApiResponse<EmployeeResponse>> deactivateEmployee(
                        @PathVariable("id") Long id,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Deactivating employee: {}", requestId, id);

                EmployeeResponse response = employeeService.deactivateEmployee(id);
                ApiResponse<EmployeeResponse> apiResponse = ApiResponse.success(
                                response,
                                "Employee deactivated successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Lấy thông tin nhân viên hiện tại (từ JWT token)
         * GET /employees/me
         * Quyền: ADMIN, HR, MANAGER, EMPLOYEE
         */
        @GetMapping("/me")
        @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER', 'EMPLOYEE')")
        public ResponseEntity<ApiResponse<EmployeeResponse>> getCurrentEmployee(
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();

                // Lấy token từ header
                String authHeader = httpRequest.getHeader("Authorization");
                if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                        throw new RuntimeException("Authorization header is missing or invalid");
                }
                String token = authHeader.substring(7);

                // Lấy userId từ token
                Long userId = jwtUtil.getUserIdFromToken(token);
                if (userId == null) {
                        throw new RuntimeException("User ID not found in token");
                }

                log.info("[RequestId: {}] Getting current employee for userId: {}", requestId, userId);

                EmployeeResponse response = employeeService.getCurrentEmployee(userId);
                ApiResponse<EmployeeResponse> apiResponse = ApiResponse.success(
                                response,
                                "Employee retrieved successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Upload avatar cho nhân viên
         * POST /employees/{id}/avatar
         * Quyền: ADMIN, HR, EMPLOYEE (EMPLOYEE chỉ upload của mình)
         */
        @PostMapping("/{id}/avatar")
        @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'EMPLOYEE')")
        public ResponseEntity<ApiResponse<EmployeeResponse>> uploadAvatar(
                        @PathVariable("id") Long id,
                        @RequestParam("file") MultipartFile file,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Uploading avatar for employee: {}", requestId, id);

                try {
                        // Lưu file
                        String avatarPath = fileStorageService.saveAvatar(file, id);

                        // Cập nhật employee
                        EmployeeResponse response = employeeService.uploadAvatar(id, avatarPath);

                        // Set full URL
                        response.setAvatarUrl(fileStorageService.getFileUrl(avatarPath));

                        ApiResponse<EmployeeResponse> apiResponse = ApiResponse.success(
                                        response,
                                        "Avatar uploaded successfully");
                        apiResponse.setRequestId(requestId);
                        apiResponse.setPath(httpRequest.getRequestURI());

                        return ResponseEntity.ok(apiResponse);
                } catch (IOException e) {
                        log.error("[RequestId: {}] Failed to upload avatar", requestId, e);
                        ApiResponse<EmployeeResponse> apiResponse = ApiResponse.error(
                                        "Failed to upload avatar: " + e.getMessage(),
                                        HttpStatus.INTERNAL_SERVER_ERROR.value());
                        apiResponse.setRequestId(requestId);
                        apiResponse.setPath(httpRequest.getRequestURI());
                        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(apiResponse);
                }
        }

        /**
         * Xóa avatar của nhân viên
         * DELETE /employees/{id}/avatar
         * Quyền: ADMIN, HR, EMPLOYEE (EMPLOYEE chỉ xóa của mình)
         */
        @DeleteMapping("/{id}/avatar")
        @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'EMPLOYEE')")
        public ResponseEntity<ApiResponse<EmployeeResponse>> deleteAvatar(
                        @PathVariable("id") Long id,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Deleting avatar for employee: {}", requestId, id);

                EmployeeResponse response = employeeService.deleteAvatar(id);
                ApiResponse<EmployeeResponse> apiResponse = ApiResponse.success(
                                response,
                                "Avatar deleted successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Upload document cho nhân viên
         * POST /employees/{id}/documents
         * Quyền: ADMIN, HR
         */
        @PostMapping("/{id}/documents")
        @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
        public ResponseEntity<ApiResponse<DocumentResponse>> uploadDocument(
                        @PathVariable("id") Long id,
                        @RequestParam("file") MultipartFile file,
                        @RequestParam("documentType") String documentType,
                        @RequestParam(value = "description", required = false) String description,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Uploading document for employee: {}, type: {}", requestId, id, documentType);

                try {
                        CreateDocumentRequest request = CreateDocumentRequest.builder()
                                        .documentType(documentType)
                                        .description(description)
                                        .build();

                        DocumentResponse response = documentService.uploadDocument(id, file, request);
                        ApiResponse<DocumentResponse> apiResponse = ApiResponse.success(
                                        response,
                                        "Document uploaded successfully",
                                        HttpStatus.CREATED.value());
                        apiResponse.setRequestId(requestId);
                        apiResponse.setPath(httpRequest.getRequestURI());

                        return ResponseEntity.status(HttpStatus.CREATED).body(apiResponse);
                } catch (IOException e) {
                        log.error("[RequestId: {}] Failed to upload document", requestId, e);
                        ApiResponse<DocumentResponse> apiResponse = ApiResponse.error(
                                        "Failed to upload document: " + e.getMessage(),
                                        HttpStatus.INTERNAL_SERVER_ERROR.value());
                        apiResponse.setRequestId(requestId);
                        apiResponse.setPath(httpRequest.getRequestURI());
                        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(apiResponse);
                }
        }

        /**
         * Parse CV từ file upload
         * POST /employees/parse-cv
         * Quyền: ADMIN, HR
         */
        @PostMapping("/parse-cv")
        @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
        public ResponseEntity<ApiResponse<CVParseResult>> parseCV(
                        @RequestParam("file") MultipartFile file,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Parsing CV file: {}", requestId, file.getOriginalFilename());

                try {
                        CVParseResult result = cvParsingService.parseCV(file);
                        ApiResponse<CVParseResult> apiResponse = ApiResponse.success(
                                        result,
                                        "CV parsed successfully",
                                        HttpStatus.OK.value());
                        apiResponse.setRequestId(requestId);
                        apiResponse.setPath(httpRequest.getRequestURI());

                        return ResponseEntity.ok(apiResponse);
                } catch (IllegalArgumentException e) {
                        log.error("[RequestId: {}] Invalid file: {}", requestId, e.getMessage());
                        ApiResponse<CVParseResult> apiResponse = ApiResponse.error(
                                        e.getMessage(),
                                        HttpStatus.BAD_REQUEST.value());
                        apiResponse.setRequestId(requestId);
                        apiResponse.setPath(httpRequest.getRequestURI());
                        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(apiResponse);
                } catch (Exception e) {
                        log.error("[RequestId: {}] Failed to parse CV", requestId, e);
                        ApiResponse<CVParseResult> apiResponse = ApiResponse.error(
                                        "Failed to parse CV: " + e.getMessage(),
                                        HttpStatus.INTERNAL_SERVER_ERROR.value());
                        apiResponse.setRequestId(requestId);
                        apiResponse.setPath(httpRequest.getRequestURI());
                        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(apiResponse);
                }
        }

        /**
         * Crop avatar từ CV với tọa độ do user chỉ định
         * POST /employees/crop-avatar
         * Quyền: ADMIN, HR
         */
        @PostMapping("/crop-avatar")
        @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
        public ResponseEntity<ApiResponse<String>> cropAvatar(
                        @RequestParam("file") MultipartFile file,
                        @RequestParam("x") int x,
                        @RequestParam("y") int y,
                        @RequestParam("width") int width,
                        @RequestParam("height") int height,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Cropping avatar at ({}, {}) size {}x{}", 
                                requestId, x, y, width, height);

                try {
                        // Validate file
                        if (file.isEmpty()) {
                                throw new IllegalArgumentException("File is empty");
                        }

                        // Validate coordinates cơ bản (chỉ kiểm tra không âm)
                        // Backend sẽ tự động điều chỉnh nếu vượt quá bounds
                        if (x < 0 || y < 0 || width <= 0 || height <= 0) {
                                throw new IllegalArgumentException(
                                        String.format("Invalid coordinates: x=%d, y=%d, width=%d, height=%d", 
                                                    x, y, width, height));
                        }

                        // Convert file to base64 images (same as parseCV)
                        List<String> imageBase64List = cvParsingService.convertFileToBase64Images(file);
                        if (imageBase64List.isEmpty()) {
                                throw new IllegalArgumentException("Failed to convert file to image");
                        }
                        
                        // Use first image
                        String imageBase64 = imageBase64List.get(0);
                        
                        // Remove data:image prefix if present (shouldn't be, but just in case)
                        if (imageBase64.contains(",")) {
                                imageBase64 = imageBase64.substring(imageBase64.indexOf(",") + 1);
                        }
                        
                        log.debug("[RequestId: {}] Image base64 length: {}, coordinates: x={}, y={}, width={}, height={}", 
                                 requestId, imageBase64.length(), x, y, width, height);
                        
                        // Crop với tọa độ user chỉ định
                        String coordinates = x + "," + y + "," + width + "," + height;
                        String avatarBase64 = cvParsingService.cropAvatarFromImage(imageBase64, coordinates);
                        
                        if (avatarBase64 == null) {
                                log.error("[RequestId: {}] cropAvatarFromImage returned null for coordinates: {}", 
                                         requestId, coordinates);
                                throw new IllegalArgumentException(
                                        String.format("Failed to crop avatar with coordinates: x=%d, y=%d, width=%d, height=%d. " +
                                                     "Please check if coordinates are within image bounds.", 
                                                     x, y, width, height));
                        }
                        
                        ApiResponse<String> apiResponse = ApiResponse.success(
                                        avatarBase64,
                                        "Avatar cropped successfully",
                                        HttpStatus.OK.value());
                        apiResponse.setRequestId(requestId);
                        apiResponse.setPath(httpRequest.getRequestURI());
                        
                        return ResponseEntity.ok(apiResponse);
                } catch (IllegalArgumentException e) {
                        log.error("[RequestId: {}] Invalid request: {}", requestId, e.getMessage());
                        ApiResponse<String> apiResponse = ApiResponse.error(
                                        e.getMessage(),
                                        HttpStatus.BAD_REQUEST.value());
                        apiResponse.setRequestId(requestId);
                        apiResponse.setPath(httpRequest.getRequestURI());
                        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(apiResponse);
                } catch (Exception e) {
                        log.error("[RequestId: {}] Failed to crop avatar", requestId, e);
                        ApiResponse<String> apiResponse = ApiResponse.error(
                                        "Failed to crop avatar: " + e.getMessage(),
                                        HttpStatus.INTERNAL_SERVER_ERROR.value());
                        apiResponse.setRequestId(requestId);
                        apiResponse.setPath(httpRequest.getRequestURI());
                        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(apiResponse);
                }
        }

        /**
         * Lấy danh sách documents của nhân viên
         * GET /employees/{id}/documents
         * Quyền: ADMIN, HR, MANAGER, EMPLOYEE (EMPLOYEE chỉ xem của mình)
         */
        @GetMapping("/{id}/documents")
        @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER', 'EMPLOYEE')")
        public ResponseEntity<ApiResponse<List<DocumentResponse>>> getDocuments(
                        @PathVariable("id") Long id,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Getting documents for employee: {}", requestId, id);

                List<DocumentResponse> response = documentService.getDocumentsByEmployeeId(id);
                ApiResponse<List<DocumentResponse>> apiResponse = ApiResponse.success(
                                response,
                                "Documents retrieved successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Lấy document theo ID
         * GET /employees/{id}/documents/{documentId}
         * Quyền: ADMIN, HR, MANAGER, EMPLOYEE (EMPLOYEE chỉ xem của mình)
         */
        @GetMapping("/{id}/documents/{documentId}")
        @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER', 'EMPLOYEE')")
        public ResponseEntity<ApiResponse<DocumentResponse>> getDocument(
                        @PathVariable("id") Long id,
                        @PathVariable("documentId") Long documentId,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Getting document: {} for employee: {}", requestId, documentId, id);

                DocumentResponse response = documentService.getDocumentById(documentId);
                ApiResponse<DocumentResponse> apiResponse = ApiResponse.success(
                                response,
                                "Document retrieved successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Xóa document
         * DELETE /employees/{id}/documents/{documentId}
         * Quyền: ADMIN, HR
         */
        @DeleteMapping("/{id}/documents/{documentId}")
        @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
        public ResponseEntity<ApiResponse<Object>> deleteDocument(
                        @PathVariable("id") Long id,
                        @PathVariable("documentId") Long documentId,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Deleting document: {} for employee: {}", requestId, documentId, id);

                documentService.deleteDocument(documentId);
                ApiResponse<Object> apiResponse = ApiResponse.success(
                                null,
                                "Document deleted successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Cập nhật KPI cho nhân viên
         * PUT /employees/{id}/kpi
         * Quyền: ADMIN, HR, MANAGER
         */
        @PutMapping("/{id}/kpi")
        @PreAuthorize("hasRole('ADMIN') or hasRole('HR') or hasRole('MANAGER')")
        public ResponseEntity<ApiResponse<KPIDataResponse>> updateKPI(
                        @PathVariable("id") Long id,
                        @Valid @RequestBody UpdateKPIRequest request,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Updating KPI for employee: {}", requestId, id);

                KPIDataResponse response = kpiService.updateKPI(
                                id,
                                request.getSalesTarget(),
                                request.getCurrentSales(),
                                request.getAttendanceRate(),
                                request.getCustomerSatisfactionScore());

                ApiResponse<KPIDataResponse> apiResponse = ApiResponse.success(
                                response,
                                "KPI updated successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Tính lại KPI cho nhân viên
         * POST /employees/{id}/kpi/calculate
         * Quyền: ADMIN, HR, MANAGER
         */
        @PostMapping("/{id}/kpi/calculate")
        @PreAuthorize("hasRole('ADMIN') or hasRole('HR') or hasRole('MANAGER')")
        public ResponseEntity<ApiResponse<java.math.BigDecimal>> calculateKPI(
                        @PathVariable("id") Long id,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Calculating KPI for employee: {}", requestId, id);

                java.math.BigDecimal kpi = kpiService.calculateKPI(id);

                ApiResponse<java.math.BigDecimal> apiResponse = ApiResponse.success(
                                kpi,
                                "KPI calculated successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Lấy KPI data của nhân viên
         * GET /employees/{id}/kpi
         * Quyền: ADMIN, HR, MANAGER, EMPLOYEE
         */
        @GetMapping("/{id}/kpi")
        @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER', 'EMPLOYEE')")
        public ResponseEntity<ApiResponse<KPIDataResponse>> getKPI(
                        @PathVariable("id") Long id,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Getting KPI data for employee: {}", requestId, id);

                KPIDataResponse response = kpiService.getKPIData(id);

                ApiResponse<KPIDataResponse> apiResponse = ApiResponse.success(
                                response,
                                "KPI data retrieved successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Lấy IP address của client từ HttpServletRequest
         * Hỗ trợ X-Forwarded-For header khi có proxy/load balancer
         */
        private String getClientIpAddress(HttpServletRequest request) {
                String ipAddress = request.getHeader("X-Forwarded-For");
                if (ipAddress == null || ipAddress.isEmpty() || "unknown".equalsIgnoreCase(ipAddress)) {
                        ipAddress = request.getHeader("X-Real-IP");
                }
                if (ipAddress == null || ipAddress.isEmpty() || "unknown".equalsIgnoreCase(ipAddress)) {
                        ipAddress = request.getHeader("Proxy-Client-IP");
                }
                if (ipAddress == null || ipAddress.isEmpty() || "unknown".equalsIgnoreCase(ipAddress)) {
                        ipAddress = request.getHeader("WL-Proxy-Client-IP");
                }
                if (ipAddress == null || ipAddress.isEmpty() || "unknown".equalsIgnoreCase(ipAddress)) {
                        ipAddress = request.getRemoteAddr();
                }
                // X-Forwarded-For có thể chứa nhiều IP, lấy IP đầu tiên
                if (ipAddress != null && ipAddress.contains(",")) {
                        ipAddress = ipAddress.split(",")[0].trim();
                }
                return ipAddress != null ? ipAddress : "unknown";
        }
}
