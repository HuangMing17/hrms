package com.godteam.services.employeeservice.service;

import com.godteam.services.employeeservice.config.RabbitMQConfig;
import com.godteam.services.employeeservice.event.AuditLogEvent;
import com.godteam.services.employeeservice.event.EmployeeCreatedEvent;
import com.godteam.services.employeeservice.event.EmployeeUpdatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

/**
 * Service to publish events to RabbitMQ
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EventPublisherService {

    private final RabbitTemplate rabbitTemplate;

    public void publishEmployeeCreated(EmployeeCreatedEvent event) {
        try {
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.NOTIFICATION_EXCHANGE,
                    RabbitMQConfig.EMPLOYEE_CREATED_ROUTING_KEY,
                    event
            );
            log.info("Published EmployeeCreatedEvent: employeeId={}", event.getEmployeeId());
        } catch (Exception e) {
            log.error("Failed to publish EmployeeCreatedEvent: {}", e.getMessage(), e);
        }
    }

    public void publishEmployeeUpdated(EmployeeUpdatedEvent event) {
        try {
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.NOTIFICATION_EXCHANGE,
                    RabbitMQConfig.EMPLOYEE_UPDATED_ROUTING_KEY,
                    event
            );
            log.info("Published EmployeeUpdatedEvent: employeeId={}", event.getEmployeeId());
        } catch (Exception e) {
            log.error("Failed to publish EmployeeUpdatedEvent: {}", e.getMessage(), e);
        }
    }

    public void publishAuditLog(AuditLogEvent event) {
        try {
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.AUDIT_EXCHANGE,
                    RabbitMQConfig.AUDIT_EMPLOYEE_ROUTING_KEY,
                    event
            );
            log.debug("Published AuditLogEvent: action={}, entity={}, entityId={}",
                    event.getAction(), event.getEntity(), event.getEntityId());
        } catch (Exception e) {
            log.error("Failed to publish AuditLogEvent: {}", e.getMessage(), e);
        }
    }
}


