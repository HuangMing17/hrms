package com.godteam.authservice.controller;

import com.godteam.authservice.dto.request.CreateUserInternalRequest;
import com.godteam.authservice.dto.response.ApiResponse;
import com.godteam.authservice.dto.response.CreateUserInternalResponse;
import com.godteam.authservice.service.AuthService;
import com.godteam.authservice.util.RequestIdGenerator;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Internal API Controller cho auth-service
 * Chỉ dành cho các service khác gọi (không expose ra ngoài)
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Slf4j
@RestController
@RequestMapping("/auth/internal")
@RequiredArgsConstructor
public class InternalAuthController {

    private final AuthService authService;

    /**
     * Tạo user mới từ internal service (employee-service)
     * POST /auth/internal/create-user
     * 
     * Note: Endpoint này cần được bảo vệ bằng API Key hoặc chỉ cho phép từ internal network
     */
    @PostMapping("/create-user")
    public ResponseEntity<ApiResponse<CreateUserInternalResponse>> createUserInternal(
            @Valid @RequestBody CreateUserInternalRequest request,
            HttpServletRequest httpRequest) {
        
        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Internal create user request for email: {}", requestId, request.getEmail());
        
        CreateUserInternalResponse response = authService.createUserInternal(request);
        
        ApiResponse<CreateUserInternalResponse> apiResponse = ApiResponse.success(
                response,
                "User created successfully with password reset link",
                HttpStatus.CREATED.value()
        );
        apiResponse.setRequestId(requestId);
        apiResponse.setPath(httpRequest.getRequestURI());
        
        return ResponseEntity.status(HttpStatus.CREATED).body(apiResponse);
    }
}

