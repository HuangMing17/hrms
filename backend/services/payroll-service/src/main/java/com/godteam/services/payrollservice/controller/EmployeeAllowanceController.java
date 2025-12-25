package com.godteam.services.payrollservice.controller;

import com.godteam.services.payrollservice.dto.request.CreateEmployeeAllowanceRequest;
import com.godteam.services.payrollservice.dto.request.UpdateEmployeeAllowanceRequest;
import com.godteam.services.payrollservice.dto.response.ApiResponse;
import com.godteam.services.payrollservice.dto.response.EmployeeAllowanceResponse;
import com.godteam.services.payrollservice.service.EmployeeAllowanceService;
import com.godteam.services.payrollservice.util.RequestIdGenerator;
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
 * REST Controller cho Employee Allowance endpoints
 */
@Slf4j
@RestController
@RequestMapping("/employee-allowances")
@RequiredArgsConstructor
public class EmployeeAllowanceController {
    
    private final EmployeeAllowanceService employeeAllowanceService;
    
    /**
     * Gán phụ cấp cho nhân viên
     * POST /employee-allowances
     * Quyền: ADMIN, HR
     */
    @PostMapping
    @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
    public ResponseEntity<ApiResponse<EmployeeAllowanceResponse>> createEmployeeAllowance(
            @Valid @RequestBody CreateEmployeeAllowanceRequest request,
            HttpServletRequest httpRequest) {
        
        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Creating employee allowance for employee: {}, allowance: {}",
                requestId, request.getEmployeeId(), request.getAllowanceId());
        
        EmployeeAllowanceResponse response = employeeAllowanceService.createEmployeeAllowance(request);
        ApiResponse<EmployeeAllowanceResponse> apiResponse = ApiResponse.success(
                response,
                "Employee allowance created successfully",
                HttpStatus.CREATED.value());
        apiResponse.setRequestId(requestId);
        apiResponse.setPath(httpRequest.getRequestURI());
        
        return ResponseEntity.status(HttpStatus.CREATED).body(apiResponse);
    }
    
    /**
     * Lấy tất cả phụ cấp của một nhân viên
     * GET /employee-allowances/employee/{employeeId}
     * Quyền: ADMIN, HR, MANAGER, EMPLOYEE (chỉ xem của chính mình)
     */
    @GetMapping("/employee/{employeeId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER', 'EMPLOYEE')")
    public ResponseEntity<ApiResponse<List<EmployeeAllowanceResponse>>> getEmployeeAllowances(
            @PathVariable("employeeId") Long employeeId,
            HttpServletRequest httpRequest) {
        
        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Getting all allowances for employee: {}", requestId, employeeId);
        
        List<EmployeeAllowanceResponse> response = employeeAllowanceService.getEmployeeAllowances(employeeId);
        ApiResponse<List<EmployeeAllowanceResponse>> apiResponse = ApiResponse.success(
                response,
                "Employee allowances retrieved successfully");
        apiResponse.setRequestId(requestId);
        apiResponse.setPath(httpRequest.getRequestURI());
        
        return ResponseEntity.ok(apiResponse);
    }
    
    /**
     * Lấy phụ cấp theo ID
     * GET /employee-allowances/{id}
     * Quyền: ADMIN, HR, MANAGER
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER')")
    public ResponseEntity<ApiResponse<EmployeeAllowanceResponse>> getEmployeeAllowanceById(
            @PathVariable("id") Long id,
            HttpServletRequest httpRequest) {
        
        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Getting employee allowance by ID: {}", requestId, id);
        
        EmployeeAllowanceResponse response = employeeAllowanceService.getEmployeeAllowanceById(id);
        ApiResponse<EmployeeAllowanceResponse> apiResponse = ApiResponse.success(
                response,
                "Employee allowance retrieved successfully");
        apiResponse.setRequestId(requestId);
        apiResponse.setPath(httpRequest.getRequestURI());
        
        return ResponseEntity.ok(apiResponse);
    }
    
    /**
     * Cập nhật phụ cấp của nhân viên
     * PUT /employee-allowances/{id}
     * Quyền: ADMIN, HR
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
    public ResponseEntity<ApiResponse<EmployeeAllowanceResponse>> updateEmployeeAllowance(
            @PathVariable("id") Long id,
            @Valid @RequestBody UpdateEmployeeAllowanceRequest request,
            HttpServletRequest httpRequest) {
        
        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Updating employee allowance: {}", requestId, id);
        
        EmployeeAllowanceResponse response = employeeAllowanceService.updateEmployeeAllowance(id, request);
        ApiResponse<EmployeeAllowanceResponse> apiResponse = ApiResponse.success(
                response,
                "Employee allowance updated successfully");
        apiResponse.setRequestId(requestId);
        apiResponse.setPath(httpRequest.getRequestURI());
        
        return ResponseEntity.ok(apiResponse);
    }
    
    /**
     * Xóa phụ cấp của nhân viên
     * DELETE /employee-allowances/{id}
     * Quyền: ADMIN, HR
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
    public ResponseEntity<ApiResponse<Void>> deleteEmployeeAllowance(
            @PathVariable("id") Long id,
            HttpServletRequest httpRequest) {
        
        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Deleting employee allowance: {}", requestId, id);
        
        employeeAllowanceService.deleteEmployeeAllowance(id);
        ApiResponse<Void> apiResponse = ApiResponse.success(
                null,
                "Employee allowance deleted successfully");
        apiResponse.setRequestId(requestId);
        apiResponse.setPath(httpRequest.getRequestURI());
        
        return ResponseEntity.ok(apiResponse);
    }
}


