package com.godteam.services.leaveservice.controller;

import com.godteam.services.leaveservice.dto.response.ApiResponse;
import com.godteam.services.leaveservice.dto.response.LeaveTypeResponse;
import com.godteam.services.leaveservice.service.LeaveTypeService;
import com.godteam.services.leaveservice.util.RequestIdGenerator;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller cho Leave Type endpoints
 */
@Slf4j
@RestController
@RequestMapping("/leave-types")
@RequiredArgsConstructor
public class LeaveTypeController {

    private final LeaveTypeService leaveTypeService;

    /**
     * Lấy tất cả leave types active
     * GET /leave-types
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<LeaveTypeResponse>>> getAllLeaveTypes(
            HttpServletRequest httpRequest) {
        
        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Getting all active leave types", requestId);
        
        List<LeaveTypeResponse> response = leaveTypeService.getAllActiveLeaveTypes();
        ApiResponse<List<LeaveTypeResponse>> apiResponse = ApiResponse.success(
                response,
                "Leave types retrieved successfully"
        );
        apiResponse.setRequestId(requestId);
        apiResponse.setPath(httpRequest.getRequestURI());
        
        return ResponseEntity.ok(apiResponse);
    }

    /**
     * Lấy leave type theo ID
     * GET /leave-types/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<LeaveTypeResponse>> getLeaveTypeById(
            @PathVariable("id") Long id,
            HttpServletRequest httpRequest) {
        
        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Getting leave type by id: {}", requestId, id);
        
        LeaveTypeResponse response = leaveTypeService.getLeaveTypeById(id);
        ApiResponse<LeaveTypeResponse> apiResponse = ApiResponse.success(
                response,
                "Leave type retrieved successfully"
        );
        apiResponse.setRequestId(requestId);
        apiResponse.setPath(httpRequest.getRequestURI());
        
        return ResponseEntity.ok(apiResponse);
    }

    /**
     * Lấy leave type theo code
     * GET /leave-types/code/{code}
     */
    @GetMapping("/code/{code}")
    public ResponseEntity<ApiResponse<LeaveTypeResponse>> getLeaveTypeByCode(
            @PathVariable("code") String code,
            HttpServletRequest httpRequest) {
        
        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Getting leave type by code: {}", requestId, code);
        
        LeaveTypeResponse response = leaveTypeService.getLeaveTypeByCode(code);
        ApiResponse<LeaveTypeResponse> apiResponse = ApiResponse.success(
                response,
                "Leave type retrieved successfully"
        );
        apiResponse.setRequestId(requestId);
        apiResponse.setPath(httpRequest.getRequestURI());
        
        return ResponseEntity.ok(apiResponse);
    }
}

