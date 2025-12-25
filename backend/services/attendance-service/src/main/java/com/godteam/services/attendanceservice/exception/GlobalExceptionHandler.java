package com.godteam.services.attendanceservice.exception;

import com.godteam.services.attendanceservice.dto.response.ApiResponse;
import com.godteam.services.attendanceservice.util.RequestIdGenerator;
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
 * Global exception handler cho Attendance Service
 * Tất cả responses đều trả về format chuẩn ApiResponse
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(AttendanceNotFoundException.class)
    public ResponseEntity<ApiResponse<Object>> handleAttendanceNotFoundException(
            AttendanceNotFoundException ex, 
            HttpServletRequest request) {
        
        String requestId = RequestIdGenerator.generate();
        log.error("[RequestId: {}] Attendance not found: {}", requestId, ex.getMessage());
        
        ApiResponse<Object> response = ApiResponse.error(
                ex.getMessage(),
                HttpStatus.NOT_FOUND.value(),
                "ATTENDANCE_NOT_FOUND",
                "AttendanceNotFoundException"
        );
        response.setRequestId(requestId);
        response.setPath(request.getRequestURI());
        
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(WorkScheduleNotFoundException.class)
    public ResponseEntity<ApiResponse<Object>> handleWorkScheduleNotFoundException(
            WorkScheduleNotFoundException ex,
            HttpServletRequest request) {

        String requestId = RequestIdGenerator.generate();
        log.error("[RequestId: {}] Work schedule not found: {}", requestId, ex.getMessage());

        ApiResponse<Object> response = ApiResponse.error(
                ex.getMessage(),
                HttpStatus.NOT_FOUND.value(),
                "WORK_SCHEDULE_NOT_FOUND",
                "WorkScheduleNotFoundException"
        );
        response.setRequestId(requestId);
        response.setPath(request.getRequestURI());

        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(AlreadyCheckedInException.class)
    public ResponseEntity<ApiResponse<Object>> handleAlreadyCheckedInException(
            AlreadyCheckedInException ex, 
            HttpServletRequest request) {
        
        String requestId = RequestIdGenerator.generate();
        log.error("[RequestId: {}] Already checked in: {}", requestId, ex.getMessage());
        
        ApiResponse<Object> response = ApiResponse.error(
                ex.getMessage(),
                HttpStatus.BAD_REQUEST.value(),
                "ALREADY_CHECKED_IN",
                "AlreadyCheckedInException"
        );
        response.setRequestId(requestId);
        response.setPath(request.getRequestURI());
        
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(AlreadyCheckedOutException.class)
    public ResponseEntity<ApiResponse<Object>> handleAlreadyCheckedOutException(
            AlreadyCheckedOutException ex, 
            HttpServletRequest request) {
        
        String requestId = RequestIdGenerator.generate();
        log.error("[RequestId: {}] Already checked out: {}", requestId, ex.getMessage());
        
        ApiResponse<Object> response = ApiResponse.error(
                ex.getMessage(),
                HttpStatus.BAD_REQUEST.value(),
                "ALREADY_CHECKED_OUT",
                "AlreadyCheckedOutException"
        );
        response.setRequestId(requestId);
        response.setPath(request.getRequestURI());
        
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(WorkShiftNotFoundException.class)
    public ResponseEntity<ApiResponse<Object>> handleWorkShiftNotFoundException(
            WorkShiftNotFoundException ex, 
            HttpServletRequest request) {
        
        String requestId = RequestIdGenerator.generate();
        log.error("[RequestId: {}] WorkShift not found: {}", requestId, ex.getMessage());
        
        ApiResponse<Object> response = ApiResponse.error(
                ex.getMessage(),
                HttpStatus.NOT_FOUND.value(),
                "WORK_SHIFT_NOT_FOUND",
                "WorkShiftNotFoundException"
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

