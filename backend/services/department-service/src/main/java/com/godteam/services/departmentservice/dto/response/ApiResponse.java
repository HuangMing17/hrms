package com.godteam.services.departmentservice.dto.response;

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
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {

    private String status;
    private Integer statusCode;
    private String message;
    private T data;
    private ErrorDetails error;
    private Map<String, List<String>> validationErrors;
    
    @Builder.Default
    private LocalDateTime timestamp = LocalDateTime.now();
    
    private String requestId;
    private String path;

    public static <T> ApiResponse<T> success(T data) {
        return ApiResponse.<T>builder()
                .status("SUCCESS")
                .statusCode(200)
                .message("Operation completed successfully")
                .data(data)
                .timestamp(LocalDateTime.now())
                .build();
    }

    public static <T> ApiResponse<T> success(T data, String message) {
        return ApiResponse.<T>builder()
                .status("SUCCESS")
                .statusCode(200)
                .message(message)
                .data(data)
                .timestamp(LocalDateTime.now())
                .build();
    }

    public static <T> ApiResponse<T> success(T data, String message, Integer statusCode) {
        return ApiResponse.<T>builder()
                .status("SUCCESS")
                .statusCode(statusCode)
                .message(message)
                .data(data)
                .timestamp(LocalDateTime.now())
                .build();
    }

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
        private String stackTrace;
    }
}

