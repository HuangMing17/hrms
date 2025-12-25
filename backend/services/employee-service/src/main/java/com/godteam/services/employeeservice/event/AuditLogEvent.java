package com.godteam.services.employeeservice.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Event published for audit logging
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLogEvent {
    private String action;
    private String entity;
    private Long entityId;
    private Long userId;
    private String username;
    private String details;
    private String requestId;
    private String ipAddress;
    private String userAgent;
}


