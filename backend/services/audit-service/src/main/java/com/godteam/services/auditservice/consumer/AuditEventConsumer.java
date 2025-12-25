package com.godteam.services.auditservice.consumer;

import com.godteam.services.auditservice.config.RabbitMQConfig;
import com.godteam.services.auditservice.dto.request.CreateAuditLogRequest;
import com.godteam.services.auditservice.event.AuditLogEvent;
import com.godteam.services.auditservice.service.AuditService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Consumer for audit events from RabbitMQ
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AuditEventConsumer {

    private final AuditService auditService;

    @RabbitListener(queues = RabbitMQConfig.AUDIT_EMPLOYEE_QUEUE)
    public void handleEmployeeAuditLog(AuditLogEvent event) {
        log.info("Received AuditLogEvent: action={}, entity={}, entityId={}",
                event.getAction(), event.getEntity(), event.getEntityId());

        try {
            CreateAuditLogRequest request = CreateAuditLogRequest.builder()
                    .action(event.getAction())
                    .entity(event.getEntity())
                    .entityId(event.getEntityId())
                    .userId(event.getUserId())
                    .username(event.getUsername())
                    .details(event.getDetails())
                    .requestId(event.getRequestId())
                    .ipAddress(event.getIpAddress())
                    .userAgent(event.getUserAgent())
                    .build();

            auditService.create(request);
            log.debug("Audit log created successfully: action={}, entityId={}",
                    event.getAction(), event.getEntityId());
        } catch (Exception e) {
            log.error("Failed to create audit log for AuditLogEvent: {}", e.getMessage(), e);
            throw e; // Re-throw to trigger retry mechanism
        }
    }

    @RabbitListener(queues = RabbitMQConfig.AUDIT_LEAVE_QUEUE)
    public void handleLeaveAuditLog(AuditLogEvent event) {
        log.info("Received Leave AuditLogEvent: action={}, entity={}, entityId={}",
                event.getAction(), event.getEntity(), event.getEntityId());

        try {
            CreateAuditLogRequest request = CreateAuditLogRequest.builder()
                    .action(event.getAction())
                    .entity(event.getEntity())
                    .entityId(event.getEntityId())
                    .userId(event.getUserId())
                    .username(event.getUsername())
                    .details(event.getDetails())
                    .requestId(event.getRequestId())
                    .ipAddress(event.getIpAddress())
                    .userAgent(event.getUserAgent())
                    .build();

            auditService.create(request);
            log.debug("Audit log created successfully: action={}, entityId={}",
                    event.getAction(), event.getEntityId());
        } catch (Exception e) {
            log.error("Failed to create audit log for Leave AuditLogEvent: {}", e.getMessage(), e);
            throw e;
        }
    }

    @RabbitListener(queues = RabbitMQConfig.AUDIT_PAYROLL_QUEUE)
    public void handlePayrollAuditLog(AuditLogEvent event) {
        log.info("Received Payroll AuditLogEvent: action={}, entity={}, entityId={}",
                event.getAction(), event.getEntity(), event.getEntityId());

        try {
            CreateAuditLogRequest request = CreateAuditLogRequest.builder()
                    .action(event.getAction())
                    .entity(event.getEntity())
                    .entityId(event.getEntityId())
                    .userId(event.getUserId())
                    .username(event.getUsername())
                    .details(event.getDetails())
                    .requestId(event.getRequestId())
                    .ipAddress(event.getIpAddress())
                    .userAgent(event.getUserAgent())
                    .build();

            auditService.create(request);
            log.debug("Audit log created successfully: action={}, entityId={}",
                    event.getAction(), event.getEntityId());
        } catch (Exception e) {
            log.error("Failed to create audit log for Payroll AuditLogEvent: {}", e.getMessage(), e);
            throw e;
        }
    }
}

