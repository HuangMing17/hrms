package com.godteam.services.departmentservice.exception;

import com.godteam.services.departmentservice.dto.response.ApiResponse;
import com.godteam.services.departmentservice.util.RequestIdGenerator;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Global exception handler cho Department Service
 * Tất cả responses đều trả về format chuẩn ApiResponse
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(DepartmentNotFoundException.class)
    public ResponseEntity<ApiResponse<Object>> handleDepartmentNotFoundException(
            DepartmentNotFoundException ex, 
            HttpServletRequest request) {
        
        String requestId = RequestIdGenerator.generate();
        log.error("[RequestId: {}] Department not found: {}", requestId, ex.getMessage());
        
        ApiResponse<Object> response = ApiResponse.error(
                ex.getMessage(),
                HttpStatus.NOT_FOUND.value(),
                "DEPARTMENT_NOT_FOUND",
                "DepartmentNotFoundException"
        );
        response.setRequestId(requestId);
        response.setPath(request.getRequestURI());
        
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(PositionNotFoundException.class)
    public ResponseEntity<ApiResponse<Object>> handlePositionNotFoundException(
            PositionNotFoundException ex, 
            HttpServletRequest request) {
        
        String requestId = RequestIdGenerator.generate();
        log.error("[RequestId: {}] Position not found: {}", requestId, ex.getMessage());
        
        ApiResponse<Object> response = ApiResponse.error(
                ex.getMessage(),
                HttpStatus.NOT_FOUND.value(),
                "POSITION_NOT_FOUND",
                "PositionNotFoundException"
        );
        response.setRequestId(requestId);
        response.setPath(request.getRequestURI());
        
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<ApiResponse<Object>> handleRuntimeException(
            RuntimeException ex, 
            HttpServletRequest request) {
        
        String requestId = RequestIdGenerator.generate();
        log.error("[RequestId: {}] Runtime exception: {}", requestId, ex.getMessage(), ex);
        
        ApiResponse<Object> response = ApiResponse.error(
                ex.getMessage(),
                HttpStatus.BAD_REQUEST.value(),
                "RUNTIME_ERROR",
                "RuntimeException"
        );
        response.setRequestId(requestId);
        response.setPath(request.getRequestURI());
        
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Object>> handleValidationException(
            MethodArgumentNotValidException ex, 
            HttpServletRequest request) {
        
        String requestId = RequestIdGenerator.generate();
        log.error("[RequestId: {}] Validation error: {}", requestId, ex.getMessage());
        
        Map<String, List<String>> validationErrors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach(error -> {
            String fieldName = ((FieldError) error).getField();
            String errorMessage = error.getDefaultMessage();
            validationErrors.computeIfAbsent(fieldName, k -> new ArrayList<>()).add(errorMessage);
        });
        
        ApiResponse<Object> response = ApiResponse.validationError(
                "Validation failed. Please check the input data.",
                validationErrors
        );
        response.setRequestId(requestId);
        response.setPath(request.getRequestURI());
        
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Object>> handleGenericException(
            Exception ex, 
            HttpServletRequest request) {
        
        String requestId = RequestIdGenerator.generate();
        log.error("[RequestId: {}] Unexpected error: {}", requestId, ex.getMessage(), ex);
        
        ApiResponse<Object> response = ApiResponse.error(
                "An unexpected error occurred. Please contact support if the problem persists.",
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                "INTERNAL_SERVER_ERROR",
                ex.getClass().getSimpleName()
        );
        response.setRequestId(requestId);
        response.setPath(request.getRequestURI());
        
        if (response.getError() != null) {
            response.getError().setDetails(ex.getMessage());
        }
        
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }
}

