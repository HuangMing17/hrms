package com.godteam.services.employeeservice.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Standard API Response Wrapper
 * Sử dụng để chuẩn hóa tất cả responses từ API
 * 
 * @param <T> Type of data
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {

    /**
     * Status của response: SUCCESS, ERROR, VALIDATION_ERROR
     */
    private String status;

    /**
     * HTTP status code
     */
    private Integer statusCode;

    /**
     * Message mô tả kết quả
     */
    private String message;

    /**
     * Data payload (chỉ có khi thành công)
     */
    private T data;

    /**
     * Error details (chỉ có khi có lỗi)
     */
    private ErrorDetails error;

    /**
     * Validation errors (chỉ có khi validation failed)
     */
    private Map<String, List<String>> validationErrors;

    /**
     * Timestamp của response
     */
    @Builder.Default
    private LocalDateTime timestamp = LocalDateTime.now();

    /**
     * Request ID để tracking
     */
    private String requestId;

    /**
     * Path của request
     */
    private String path;

    /**
     * Tạo success response
     */
    public static <T> ApiResponse<T> success(T data) {
        return ApiResponse.<T>builder()
                .status("SUCCESS")
                .statusCode(200)
                .message("Operation completed successfully")
                .data(data)
                .timestamp(LocalDateTime.now())
                .build();
    }

    /**
     * Tạo success response với custom message
     */
    public static <T> ApiResponse<T> success(T data, String message) {
        return ApiResponse.<T>builder()
                .status("SUCCESS")
                .statusCode(200)
                .message(message)
                .data(data)
                .timestamp(LocalDateTime.now())
                .build();
    }

    /**
     * Tạo success response với status code
     */
    public static <T> ApiResponse<T> success(T data, String message, Integer statusCode) {
        return ApiResponse.<T>builder()
                .status("SUCCESS")
                .statusCode(statusCode)
                .message(message)
                .data(data)
                .timestamp(LocalDateTime.now())
                .build();
    }

    /**
     * Tạo error response
     */
    public static <T> ApiResponse<T> error(String message, Integer statusCode) {
        return ApiResponse.<T>builder()
                .status("ERROR")
                .statusCode(statusCode)
                .message(message)
                .error(ErrorDetails.builder()
                        .code(String.valueOf(statusCode))
                        .message(message)
                        .build())
                .timestamp(LocalDateTime.now())
                .build();
    }

    /**
     * Tạo error response với error details
     */
    public static <T> ApiResponse<T> error(String message, Integer statusCode, String errorCode, String errorType) {
        return ApiResponse.<T>builder()
                .status("ERROR")
                .statusCode(statusCode)
                .message(message)
                .error(ErrorDetails.builder()
                        .code(errorCode)
                        .message(message)
                        .type(errorType)
                        .build())
                .timestamp(LocalDateTime.now())
                .build();
    }

    /**
     * Tạo validation error response
     */
    public static <T> ApiResponse<T> validationError(String message, Map<String, List<String>> validationErrors) {
        return ApiResponse.<T>builder()
                .status("VALIDATION_ERROR")
                .statusCode(400)
                .message(message)
                .validationErrors(validationErrors)
                .error(ErrorDetails.builder()
                        .code("VALIDATION_FAILED")
                        .message(message)
                        .type("ValidationException")
                        .build())
                .timestamp(LocalDateTime.now())
                .build();
    }

    /**
     * Error details nested class
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class ErrorDetails {
        private String code;
        private String message;
        private String type;
        private String details;
        private String stackTrace; // Chỉ hiển thị trong dev mode
    }
}

