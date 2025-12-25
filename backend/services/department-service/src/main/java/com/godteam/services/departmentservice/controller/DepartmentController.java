package com.godteam.services.departmentservice.controller;

import com.godteam.services.departmentservice.dto.request.AssignManagerRequest;
import com.godteam.services.departmentservice.dto.request.CreateDepartmentRequest;
import com.godteam.services.departmentservice.dto.request.UpdateDepartmentRequest;
import com.godteam.services.departmentservice.dto.response.ApiResponse;
import com.godteam.services.departmentservice.dto.response.DepartmentResponse;
import com.godteam.services.departmentservice.dto.response.DepartmentStatisticsResponse;
import com.godteam.services.departmentservice.service.DepartmentService;
import com.godteam.services.departmentservice.util.RequestIdGenerator;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller cho Department endpoints
 * Tất cả responses đều trả về format chuẩn ApiResponse
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Slf4j
@RestController
@RequestMapping("/departments")
@RequiredArgsConstructor
public class DepartmentController {

        private final DepartmentService departmentService;

        /**
         * Tạo department mới
         * POST /departments
         * Quyền: ADMIN, HR
         */
        @PostMapping
        @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
        public ResponseEntity<ApiResponse<DepartmentResponse>> createDepartment(
                        @Valid @RequestBody CreateDepartmentRequest request,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Creating new department: {}", requestId, request.getCode());

                DepartmentResponse response = departmentService.createDepartment(request);
                ApiResponse<DepartmentResponse> apiResponse = ApiResponse.success(
                                response,
                                "Department created successfully",
                                HttpStatus.CREATED.value());
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.status(HttpStatus.CREATED).body(apiResponse);
        }

        /**
         * Cập nhật department
         * PUT /departments/{id}
         * Quyền: ADMIN, HR
         */
        @PutMapping("/{id}")
        @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
        public ResponseEntity<ApiResponse<DepartmentResponse>> updateDepartment(
                        @PathVariable("id") Long id,
                        @Valid @RequestBody UpdateDepartmentRequest request,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Updating department: {}", requestId, id);

                DepartmentResponse response = departmentService.updateDepartment(id, request);
                ApiResponse<DepartmentResponse> apiResponse = ApiResponse.success(
                                response,
                                "Department updated successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Lấy department theo ID
         * GET /departments/{id}
         * Quyền: ADMIN, HR, MANAGER, EMPLOYEE
         */
        @GetMapping("/{id}")
        @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER', 'EMPLOYEE')")
        public ResponseEntity<ApiResponse<DepartmentResponse>> getDepartmentById(
                        @PathVariable("id") Long id,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Getting department by id: {}", requestId, id);

                DepartmentResponse response = departmentService.getDepartmentById(id);
                ApiResponse<DepartmentResponse> apiResponse = ApiResponse.success(
                                response,
                                "Department retrieved successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Internal endpoint: Lấy department theo ID (không cần authentication)
         * GET /departments/internal/{id}
         * Dùng cho service-to-service calls (ví dụ: Employee Service)
         */
        @GetMapping("/internal/{id}")
        public ResponseEntity<ApiResponse<DepartmentResponse>> getDepartmentByIdInternal(
                        @PathVariable("id") Long id,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.debug("[RequestId: {}] Internal call - Getting department by id: {}", requestId, id);

                DepartmentResponse response = departmentService.getDepartmentById(id);
                ApiResponse<DepartmentResponse> apiResponse = ApiResponse.success(
                                response,
                                "Department retrieved successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Lấy department theo code
         * GET /departments/code/{code}
         * Quyền: ADMIN, HR, MANAGER, EMPLOYEE
         */
        @GetMapping("/code/{code}")
        @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER', 'EMPLOYEE')")
        public ResponseEntity<ApiResponse<DepartmentResponse>> getDepartmentByCode(
                        @PathVariable("code") String code,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Getting department by code: {}", requestId, code);

                DepartmentResponse response = departmentService.getDepartmentByCode(code);
                ApiResponse<DepartmentResponse> apiResponse = ApiResponse.success(
                                response,
                                "Department retrieved successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Lấy tất cả departments active
         * GET /departments
         * Quyền: ADMIN, HR, MANAGER, EMPLOYEE
         */
        @GetMapping
        @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER', 'EMPLOYEE')")
        public ResponseEntity<ApiResponse<List<DepartmentResponse>>> getAllDepartments(
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Getting all active departments", requestId);

                List<DepartmentResponse> response = departmentService.getAllActiveDepartments();
                ApiResponse<List<DepartmentResponse>> apiResponse = ApiResponse.success(
                                response,
                                "Departments retrieved successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Lấy root departments (không có parent)
         * GET /departments/root
         * Quyền: ADMIN, HR, MANAGER, EMPLOYEE
         */
        @GetMapping("/root")
        @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER', 'EMPLOYEE')")
        public ResponseEntity<ApiResponse<List<DepartmentResponse>>> getRootDepartments(
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Getting root departments", requestId);

                List<DepartmentResponse> response = departmentService.getRootDepartments();
                ApiResponse<List<DepartmentResponse>> apiResponse = ApiResponse.success(
                                response,
                                "Root departments retrieved successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Lấy departments theo parent
         * GET /departments/parent/{parentId}
         * Quyền: ADMIN, HR, MANAGER, EMPLOYEE
         */
        @GetMapping("/parent/{parentId}")
        @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER', 'EMPLOYEE')")
        public ResponseEntity<ApiResponse<List<DepartmentResponse>>> getDepartmentsByParent(
                        @PathVariable("parentId") Long parentId,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Getting departments by parent: {}", requestId, parentId);

                List<DepartmentResponse> response = departmentService.getDepartmentsByParent(parentId);
                ApiResponse<List<DepartmentResponse>> apiResponse = ApiResponse.success(
                                response,
                                "Departments retrieved successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Xóa department (soft delete)
         * DELETE /departments/{id}
         * Quyền: ADMIN, HR
         */
        @DeleteMapping("/{id}")
        @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
        public ResponseEntity<ApiResponse<Object>> deleteDepartment(
                        @PathVariable("id") Long id,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Deleting department: {}", requestId, id);

                departmentService.deleteDepartment(id);
                ApiResponse<Object> apiResponse = ApiResponse.success(
                                null,
                                "Department deleted successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Gán trưởng phòng cho department
         * PUT /departments/{id}/manager
         * Quyền: ADMIN, HR
         */
        @PutMapping("/{id}/manager")
        @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
        public ResponseEntity<ApiResponse<DepartmentResponse>> assignManager(
                        @PathVariable("id") Long id,
                        @Valid @RequestBody AssignManagerRequest request,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Assigning manager {} to department {}", requestId, request.getManagerId(),
                                id);

                DepartmentResponse response = departmentService.assignManager(id, request.getManagerId());
                ApiResponse<DepartmentResponse> apiResponse = ApiResponse.success(
                                response,
                                "Manager assigned successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Xóa trưởng phòng khỏi department
         * DELETE /departments/{id}/manager
         * Quyền: ADMIN, HR
         */
        @DeleteMapping("/{id}/manager")
        @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
        public ResponseEntity<ApiResponse<DepartmentResponse>> removeManager(
                        @PathVariable("id") Long id,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Removing manager from department {}", requestId, id);

                DepartmentResponse response = departmentService.removeManager(id);
                ApiResponse<DepartmentResponse> apiResponse = ApiResponse.success(
                                response,
                                "Manager removed successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Kích hoạt department
         * PATCH /departments/{id}/activate
         * Quyền: ADMIN, HR
         */
        @PatchMapping("/{id}/activate")
        @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
        public ResponseEntity<ApiResponse<DepartmentResponse>> activateDepartment(
                        @PathVariable("id") Long id,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Activating department: {}", requestId, id);

                DepartmentResponse response = departmentService.activateDepartment(id);
                ApiResponse<DepartmentResponse> apiResponse = ApiResponse.success(
                                response,
                                "Department activated successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Vô hiệu hóa department
         * PATCH /departments/{id}/deactivate
         * Quyền: ADMIN, HR
         */
        @PatchMapping("/{id}/deactivate")
        @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
        public ResponseEntity<ApiResponse<DepartmentResponse>> deactivateDepartment(
                        @PathVariable("id") Long id,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Deactivating department: {}", requestId, id);

                DepartmentResponse response = departmentService.deactivateDepartment(id);
                ApiResponse<DepartmentResponse> apiResponse = ApiResponse.success(
                                response,
                                "Department deactivated successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Tìm kiếm departments
         * GET /departments/search
         * Quyền: ADMIN, HR, MANAGER, EMPLOYEE
         */
        @GetMapping("/search")
        @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER', 'EMPLOYEE')")
        public ResponseEntity<ApiResponse<List<DepartmentResponse>>> searchDepartments(
                        @RequestParam(value = "keyword", required = false) String keyword,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Searching departments with keyword: {}", requestId, keyword);

                List<DepartmentResponse> response = departmentService.searchDepartments(keyword);
                ApiResponse<List<DepartmentResponse>> apiResponse = ApiResponse.success(
                                response,
                                "Departments retrieved successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Lấy thống kê department
         * GET /departments/{id}/statistics
         * Quyền: ADMIN, HR, MANAGER, EMPLOYEE
         */
        @GetMapping("/{id}/statistics")
        @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER', 'EMPLOYEE')")
        public ResponseEntity<ApiResponse<DepartmentStatisticsResponse>> getDepartmentStatistics(
                        @PathVariable("id") Long id,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Getting statistics for department: {}", requestId, id);

                DepartmentStatisticsResponse response = departmentService.getDepartmentStatistics(id);
                ApiResponse<DepartmentStatisticsResponse> apiResponse = ApiResponse.success(
                                response,
                                "Department statistics retrieved successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }
}
