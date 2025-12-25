package com.godteam.services.employeeservice.exception;

import com.godteam.services.employeeservice.dto.response.ApiResponse;
import com.godteam.services.employeeservice.util.RequestIdGenerator;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.regex.Matcher;

/**
 * Global exception handler cho Employee Service
 * Tất cả responses đều trả về format chuẩn ApiResponse
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(EmployeeNotFoundException.class)
    public ResponseEntity<ApiResponse<Object>> handleEmployeeNotFoundException(
            EmployeeNotFoundException ex, 
            HttpServletRequest request) {
        
        String requestId = RequestIdGenerator.generate();
        log.error("[RequestId: {}] Employee not found: {}", requestId, ex.getMessage());
        
        ApiResponse<Object> response = ApiResponse.error(
                ex.getMessage(),
                HttpStatus.NOT_FOUND.value(),
                "EMPLOYEE_NOT_FOUND",
                "EmployeeNotFoundException"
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
        
        // Group validation errors by field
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

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<Object>> handleIllegalArgumentException(
            IllegalArgumentException ex, 
            HttpServletRequest request) {
        
        String requestId = RequestIdGenerator.generate();
        log.error("[RequestId: {}] Illegal argument: {}", requestId, ex.getMessage());
        
        ApiResponse<Object> response = ApiResponse.error(
                ex.getMessage(),
                HttpStatus.BAD_REQUEST.value(),
                "ILLEGAL_ARGUMENT",
                "IllegalArgumentException"
        );
        response.setRequestId(requestId);
        response.setPath(request.getRequestURI());
        
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse<Object>> handleDataIntegrityViolationException(
            DataIntegrityViolationException ex, 
            HttpServletRequest request) {
        
        String requestId = RequestIdGenerator.generate();
        log.error("[RequestId: {}] Data integrity violation: {}", requestId, ex.getMessage());
        
        // Parse error message từ exception
        String errorMessage = "Dữ liệu không hợp lệ hoặc đã tồn tại trong hệ thống.";
        String rootCause = ex.getRootCause() != null ? ex.getRootCause().getMessage() : ex.getMessage();
        
        // Kiểm tra các trường hợp cụ thể
        if (rootCause != null) {
            if (rootCause.contains("employees_email_key")) {
                // Extract email từ error message
                String email = extractEmailFromError(rootCause);
                errorMessage = email != null 
                    ? "Email " + email + " đã được sử dụng. Vui lòng sử dụng email khác."
                    : "Email đã được sử dụng trong hệ thống. Vui lòng sử dụng email khác.";
            } else if (rootCause.contains("employees_employee_code_key")) {
                errorMessage = "Mã nhân viên đã tồn tại. Vui lòng thử lại.";
            } else if (rootCause.contains("employees_national_id_key")) {
                errorMessage = "Số CMND/CCCD đã được sử dụng. Vui lòng kiểm tra lại.";
            } else if (rootCause.contains("duplicate key")) {
                errorMessage = "Dữ liệu đã tồn tại trong hệ thống. Vui lòng kiểm tra lại thông tin.";
            }
        }
        
        ApiResponse<Object> response = ApiResponse.error(
                errorMessage,
                HttpStatus.CONFLICT.value(),
                "DATA_INTEGRITY_VIOLATION",
                "DataIntegrityViolationException"
        );
        response.setRequestId(requestId);
        response.setPath(request.getRequestURI());
        
        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }
    
    /**
     * Extract email từ error message
     */
    private String extractEmailFromError(String errorMessage) {
        try {
            // Pattern: Key (email)=(hoangminhtk17@gmail.com) already exists
            Pattern pattern = Pattern.compile("Key \\(email\\)=\\(([^)]+)\\)");
            Matcher matcher = pattern.matcher(errorMessage);
            if (matcher.find()) {
                return matcher.group(1);
            }
        } catch (Exception e) {
            log.warn("Could not extract email from error message: {}", e.getMessage());
        }
        return null;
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
        
        // Chỉ hiển thị stack trace trong dev mode (có thể config qua application.yml)
        if (response.getError() != null) {
            response.getError().setDetails(ex.getMessage());
        }
        
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }
}

