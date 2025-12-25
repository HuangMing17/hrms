package com.godteam.services.payrollservice.controller;

import com.godteam.services.payrollservice.dto.request.CreateAllowanceRequest;
import com.godteam.services.payrollservice.dto.request.UpdateAllowanceRequest;
import com.godteam.services.payrollservice.dto.response.AllowanceResponse;
import com.godteam.services.payrollservice.dto.response.ApiResponse;
import com.godteam.services.payrollservice.service.AllowanceService;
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
 * REST Controller cho Allowance endpoints
 */
@Slf4j
@RestController
@RequestMapping("/allowances")
@RequiredArgsConstructor
public class AllowanceController {
    
    private final AllowanceService allowanceService;
    
    /**
     * Tạo allowance mới
     * POST /allowances
     */
    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    public ResponseEntity<ApiResponse<AllowanceResponse>> createAllowance(
            @Valid @RequestBody CreateAllowanceRequest request,
            HttpServletRequest httpRequest) {
        
        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Creating allowance: {}", requestId, request.getName());
        
        AllowanceResponse response = allowanceService.createAllowance(request);
        ApiResponse<AllowanceResponse> apiResponse = ApiResponse.success(
                response,
                "Allowance created successfully");
        apiResponse.setRequestId(requestId);
        apiResponse.setPath(httpRequest.getRequestURI());
        
        return ResponseEntity.status(HttpStatus.CREATED).body(apiResponse);
    }
    
    /**
     * Lấy tất cả allowances
     * GET /allowances
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER')")
    public ResponseEntity<ApiResponse<List<AllowanceResponse>>> getAllAllowances(
            HttpServletRequest httpRequest) {
        
        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Getting all allowances", requestId);
        
        List<AllowanceResponse> response = allowanceService.getAllAllowances();
        ApiResponse<List<AllowanceResponse>> apiResponse = ApiResponse.success(
                response,
                "Allowances retrieved successfully");
        apiResponse.setRequestId(requestId);
        apiResponse.setPath(httpRequest.getRequestURI());
        
        return ResponseEntity.ok(apiResponse);
    }
    
    /**
     * Lấy allowance theo ID
     * GET /allowances/{id}
     */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER')")
    public ResponseEntity<ApiResponse<AllowanceResponse>> getAllowanceById(
            @PathVariable("id") Long id,
            HttpServletRequest httpRequest) {
        
        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Getting allowance by ID: {}", requestId, id);
        
        AllowanceResponse response = allowanceService.getAllowanceById(id);
        ApiResponse<AllowanceResponse> apiResponse = ApiResponse.success(
                response,
                "Allowance retrieved successfully");
        apiResponse.setRequestId(requestId);
        apiResponse.setPath(httpRequest.getRequestURI());
        
        return ResponseEntity.ok(apiResponse);
    }
    
    /**
     * Cập nhật allowance
     * PUT /allowances/{id}
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    public ResponseEntity<ApiResponse<AllowanceResponse>> updateAllowance(
            @PathVariable("id") Long id,
            @Valid @RequestBody UpdateAllowanceRequest request,
            HttpServletRequest httpRequest) {
        
        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Updating allowance with ID: {}", requestId, id);
        
        AllowanceResponse response = allowanceService.updateAllowance(id, request);
        ApiResponse<AllowanceResponse> apiResponse = ApiResponse.success(
                response,
                "Allowance updated successfully");
        apiResponse.setRequestId(requestId);
        apiResponse.setPath(httpRequest.getRequestURI());
        
        return ResponseEntity.ok(apiResponse);
    }
    
    /**
     * Xóa allowance
     * DELETE /allowances/{id}
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    public ResponseEntity<ApiResponse<Void>> deleteAllowance(
            @PathVariable("id") Long id,
            HttpServletRequest httpRequest) {
        
        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Deleting allowance with ID: {}", requestId, id);
        
        allowanceService.deleteAllowance(id);
        ApiResponse<Void> apiResponse = ApiResponse.success(
                null,
                "Allowance deleted successfully");
        apiResponse.setRequestId(requestId);
        apiResponse.setPath(httpRequest.getRequestURI());
        
        return ResponseEntity.ok(apiResponse);
    }
}


