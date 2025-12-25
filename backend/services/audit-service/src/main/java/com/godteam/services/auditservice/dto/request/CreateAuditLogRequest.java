package com.godteam.services.auditservice.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateAuditLogRequest {

    @NotBlank(message = "Action is required")
    @Size(max = 100, message = "Action cannot exceed 100 characters")
    private String action;

    @Size(max = 100, message = "Entity cannot exceed 100 characters")
    private String entity;

    private Long entityId;

    private Long userId;

    @Size(max = 150, message = "Username cannot exceed 150 characters")
    private String username;

    @Size(max = 64, message = "IP address cannot exceed 64 characters")
    private String ipAddress;

    @Size(max = 500, message = "User agent cannot exceed 500 characters")
    private String userAgent;

    @Size(max = 64, message = "Request ID cannot exceed 64 characters")
    private String requestId;

    private String details;
}
