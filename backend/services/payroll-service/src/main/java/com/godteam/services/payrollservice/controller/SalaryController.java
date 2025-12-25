package com.godteam.services.payrollservice.controller;

import com.godteam.services.payrollservice.dto.request.CreateSalaryRequest;
import com.godteam.services.payrollservice.dto.request.UpdateSalaryRequest;
import com.godteam.services.payrollservice.dto.response.ApiResponse;
import com.godteam.services.payrollservice.dto.response.SalaryResponse;
import com.godteam.services.payrollservice.scheduler.SalaryActivationScheduler;
import com.godteam.services.payrollservice.service.SalaryService;
import com.godteam.services.payrollservice.util.RequestIdGenerator;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * REST Controller cho Salary endpoints
 */
@Slf4j
@RestController
@RequestMapping("/salaries")
@RequiredArgsConstructor
public class SalaryController {

    private final SalaryService salaryService;
    private final SalaryActivationScheduler salaryActivationScheduler;

    /**
     * Lấy lương hiện tại của nhân viên
     * GET /salaries/employee/{employeeId}/current
     */
    @GetMapping("/employee/{employeeId}/current")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER', 'EMPLOYEE')")
    public ResponseEntity<ApiResponse<SalaryResponse>> getCurrentSalary(
            @PathVariable("employeeId") Long employeeId,
            HttpServletRequest httpRequest) {

        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Getting current salary for employee: {}", requestId, employeeId);

        SalaryResponse response = salaryService.getCurrentSalaryByEmployee(employeeId);
        ApiResponse<SalaryResponse> apiResponse = ApiResponse.success(
                response,
                "Current salary retrieved successfully");
        apiResponse.setRequestId(requestId);
        apiResponse.setPath(httpRequest.getRequestURI());

        return ResponseEntity.ok(apiResponse);
    }

    /**
     * Lấy lịch sử lương của nhân viên
     * GET /salaries/employee/{employeeId}/history
     */
    @GetMapping("/employee/{employeeId}/history")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER', 'EMPLOYEE')")
    public ResponseEntity<ApiResponse<List<SalaryResponse>>> getSalaryHistory(
            @PathVariable("employeeId") Long employeeId,
            HttpServletRequest httpRequest) {

        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Getting salary history for employee: {}", requestId, employeeId);

        List<SalaryResponse> response = salaryService.getSalaryHistoryByEmployee(employeeId);
        ApiResponse<List<SalaryResponse>> apiResponse = ApiResponse.success(
                response,
                "Salary history retrieved successfully");
        apiResponse.setRequestId(requestId);
        apiResponse.setPath(httpRequest.getRequestURI());

        return ResponseEntity.ok(apiResponse);
    }

    /**
     * Tạo salary record mới cho nhân viên
     * POST /salaries/employee/{employeeId}
     * Quyền: ADMIN, HR
     */
    @PostMapping("/employee/{employeeId}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
    public ResponseEntity<ApiResponse<SalaryResponse>> createSalary(
            @PathVariable("employeeId") Long employeeId,
            @Valid @RequestBody CreateSalaryRequest request,
            HttpServletRequest httpRequest) {

        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Creating salary for employee: {}", requestId, employeeId);

        SalaryResponse response = salaryService.createSalary(employeeId, request);
        ApiResponse<SalaryResponse> apiResponse = ApiResponse.success(
                response,
                "Salary created successfully");
        apiResponse.setRequestId(requestId);
        apiResponse.setPath(httpRequest.getRequestURI());

        return ResponseEntity.status(HttpStatus.CREATED).body(apiResponse);
    }

    /**
     * Cập nhật thông tin salary
     * PUT /salaries/{id}
     * Quyền: ADMIN, HR
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
    public ResponseEntity<ApiResponse<SalaryResponse>> updateSalary(
            @PathVariable("id") Long id,
            @Valid @RequestBody UpdateSalaryRequest request,
            HttpServletRequest httpRequest) {

        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Updating salary: {}", requestId, id);

        SalaryResponse response = salaryService.updateSalary(id, request);
        ApiResponse<SalaryResponse> apiResponse = ApiResponse.success(
                response,
                "Salary updated successfully");
        apiResponse.setRequestId(requestId);
        apiResponse.setPath(httpRequest.getRequestURI());

        return ResponseEntity.ok(apiResponse);
    }

    /**
     * Xóa salary (soft delete)
     * DELETE /salaries/{id}
     * Quyền: ADMIN, HR
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
    public ResponseEntity<ApiResponse<Void>> deleteSalary(
            @PathVariable("id") Long id,
            HttpServletRequest httpRequest) {

        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Deleting salary: {}", requestId, id);

        salaryService.deleteSalary(id);
        ApiResponse<Void> apiResponse = ApiResponse.success(
                null,
                "Salary deleted successfully");
        apiResponse.setRequestId(requestId);
        apiResponse.setPath(httpRequest.getRequestURI());

        return ResponseEntity.ok(apiResponse);
    }

    /**
     * Internal endpoint: Tự động tạo salary từ baseSalary
     * POST /salaries/internal/auto-create
     * Không cần authentication (dùng cho service-to-service calls)
     * Employee Service sẽ gọi endpoint này khi tạo nhân viên mới hoặc gán chức vụ
     */
    @PostMapping("/internal/auto-create")
    public ResponseEntity<ApiResponse<SalaryResponse>> autoCreateSalary(
            @RequestBody java.util.Map<String, Object> requestBody,
            HttpServletRequest httpRequest) {

        String requestId = RequestIdGenerator.generate();
        log.debug("[RequestId: {}] Internal call - Auto-creating salary", requestId);

        try {
            Long employeeId = Long.valueOf(requestBody.get("employeeId").toString());
            java.math.BigDecimal baseSalary = new java.math.BigDecimal(requestBody.get("baseSalary").toString());

            SalaryResponse response = salaryService.autoCreateSalaryFromBaseSalary(employeeId, baseSalary);
            ApiResponse<SalaryResponse> apiResponse = ApiResponse.success(
                    response,
                    "Salary auto-created successfully",
                    HttpStatus.CREATED.value());
            apiResponse.setRequestId(requestId);
            apiResponse.setPath(httpRequest.getRequestURI());

            return ResponseEntity.status(HttpStatus.CREATED).body(apiResponse);
        } catch (Exception e) {
            log.error("[RequestId: {}] Error auto-creating salary: {}", requestId, e.getMessage(), e);
            ApiResponse<SalaryResponse> apiResponse = ApiResponse.error(
                    "Failed to auto-create salary: " + e.getMessage(),
                    HttpStatus.BAD_REQUEST.value());
            apiResponse.setRequestId(requestId);
            apiResponse.setPath(httpRequest.getRequestURI());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(apiResponse);
        }
    }

    /**
     * Internal endpoint: Cập nhật salary khi thăng chức nhân viên
     * POST /salaries/internal/promotion-update
     * Không cần authentication (dùng cho service-to-service calls)
     * Employee Service sẽ gọi endpoint này khi thăng chức nhân viên
     */
    @PostMapping("/internal/promotion-update")
    public ResponseEntity<ApiResponse<SalaryResponse>> updateSalaryOnPromotion(
            @RequestBody java.util.Map<String, Object> requestBody,
            HttpServletRequest httpRequest) {

        String requestId = RequestIdGenerator.generate();
        log.debug("[RequestId: {}] Internal call - Updating salary on promotion", requestId);

        try {
            Long employeeId = Long.valueOf(requestBody.get("employeeId").toString());
            java.math.BigDecimal newBaseSalary = new java.math.BigDecimal(requestBody.get("newBaseSalary").toString());
            java.time.LocalDate effectiveDate = java.time.LocalDate.parse(requestBody.get("effectiveDate").toString());

            SalaryResponse response = salaryService.updateSalaryOnPromotion(employeeId, newBaseSalary, effectiveDate);
            
            if (response == null) {
                // BaseSalary không thay đổi, không tạo salary mới
                ApiResponse<SalaryResponse> apiResponse = ApiResponse.success(
                        null,
                        "BaseSalary unchanged, no new salary created",
                        HttpStatus.OK.value());
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());
                return ResponseEntity.ok(apiResponse);
            }

            ApiResponse<SalaryResponse> apiResponse = ApiResponse.success(
                    response,
                    "Salary updated successfully on promotion",
                    HttpStatus.OK.value());
            apiResponse.setRequestId(requestId);
            apiResponse.setPath(httpRequest.getRequestURI());

            return ResponseEntity.ok(apiResponse);
        } catch (Exception e) {
            log.error("[RequestId: {}] Error updating salary on promotion: {}", requestId, e.getMessage(), e);
            ApiResponse<SalaryResponse> apiResponse = ApiResponse.error(
                    "Failed to update salary on promotion: " + e.getMessage(),
                    HttpStatus.BAD_REQUEST.value());
            apiResponse.setRequestId(requestId);
            apiResponse.setPath(httpRequest.getRequestURI());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(apiResponse);
        }
    }

    /**
     * Test endpoint: Trigger salary activation scheduler thủ công
     * POST /salaries/internal/test-activation
     * Chỉ dùng cho testing, không cần authentication
     */
    @PostMapping("/internal/test-activation")
    public ResponseEntity<ApiResponse<Map<String, Object>>> testActivationScheduler(
            HttpServletRequest httpRequest) {

        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Test endpoint - Triggering salary activation scheduler", requestId);

        try {
            // Gọi scheduler method trực tiếp để test
            salaryActivationScheduler.activateSalariesForToday();
            
            Map<String, Object> result = new HashMap<>();
            result.put("message", "Scheduler triggered successfully");
            result.put("timestamp", java.time.LocalDateTime.now().toString());
            result.put("date", java.time.LocalDate.now().toString());
            
            ApiResponse<Map<String, Object>> apiResponse = ApiResponse.success(
                    result,
                    "Salary activation scheduler triggered successfully");
            apiResponse.setRequestId(requestId);
            apiResponse.setPath(httpRequest.getRequestURI());

            return ResponseEntity.ok(apiResponse);
        } catch (Exception e) {
            log.error("[RequestId: {}] Error triggering scheduler: {}", requestId, e.getMessage(), e);
            ApiResponse<Map<String, Object>> apiResponse = ApiResponse.error(
                    "Failed to trigger scheduler: " + e.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR.value());
            apiResponse.setRequestId(requestId);
            apiResponse.setPath(httpRequest.getRequestURI());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(apiResponse);
        }
    }
}
