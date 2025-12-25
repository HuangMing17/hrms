package com.godteam.services.leaveservice.service;

import com.godteam.services.leaveservice.config.RabbitMQConfig;
import com.godteam.services.leaveservice.event.AuditLogEvent;
import com.godteam.services.leaveservice.event.LeaveRequestApprovedEvent;
import com.godteam.services.leaveservice.event.LeaveRequestCreatedEvent;
import com.godteam.services.leaveservice.event.LeaveRequestRejectedEvent;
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

    public void publishLeaveRequestApproved(LeaveRequestApprovedEvent event) {
        try {
            log.info("========================================");
            log.info("PUBLISHING LeaveRequestApprovedEvent");
            log.info("Exchange: {}", RabbitMQConfig.NOTIFICATION_EXCHANGE);
            log.info("RoutingKey: {}", RabbitMQConfig.LEAVE_APPROVED_ROUTING_KEY);
            log.info("LeaveRequestId: {}", event.getLeaveRequestId());
            log.info("EmployeeId: {}", event.getEmployeeId());
            log.info("EmployeeEmail: {}", event.getEmployeeEmail());
            log.info("========================================");
            
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.NOTIFICATION_EXCHANGE,
                    RabbitMQConfig.LEAVE_APPROVED_ROUTING_KEY,
                    event);
            
            log.info("✅ Successfully published LeaveRequestApprovedEvent to RabbitMQ");
        } catch (Exception e) {
            log.error("❌ FAILED to publish LeaveRequestApprovedEvent: {}", e.getMessage(), e);
            // Don't throw - event publishing failure shouldn't break business logic
        }
    }

    public void publishLeaveRequestRejected(LeaveRequestRejectedEvent event) {
        try {
            log.info("========================================");
            log.info("PUBLISHING LeaveRequestRejectedEvent");
            log.info("Exchange: {}", RabbitMQConfig.NOTIFICATION_EXCHANGE);
            log.info("RoutingKey: {}", RabbitMQConfig.LEAVE_REJECTED_ROUTING_KEY);
            log.info("LeaveRequestId: {}", event.getLeaveRequestId());
            log.info("EmployeeId: {}", event.getEmployeeId());
            log.info("EmployeeEmail: {}", event.getEmployeeEmail());
            log.info("========================================");
            
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.NOTIFICATION_EXCHANGE,
                    RabbitMQConfig.LEAVE_REJECTED_ROUTING_KEY,
                    event);
            
            log.info("✅ Successfully published LeaveRequestRejectedEvent to RabbitMQ");
        } catch (Exception e) {
            log.error("❌ FAILED to publish LeaveRequestRejectedEvent: {}", e.getMessage(), e);
        }
    }

    public void publishLeaveRequestCreated(LeaveRequestCreatedEvent event) {
        try {
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.NOTIFICATION_EXCHANGE,
                    RabbitMQConfig.LEAVE_CREATED_ROUTING_KEY,
                    event);
            log.info("Published LeaveRequestCreatedEvent: leaveRequestId={}, employeeId={}",
                    event.getLeaveRequestId(), event.getEmployeeId());
        } catch (Exception e) {
            log.error("Failed to publish LeaveRequestCreatedEvent: {}", e.getMessage(), e);
        }
    }

    public void publishAuditLog(AuditLogEvent event) {
        try {
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.AUDIT_EXCHANGE,
                    RabbitMQConfig.AUDIT_LEAVE_ROUTING_KEY,
                    event);
            log.debug("Published AuditLogEvent: action={}, entity={}, entityId={}",
                    event.getAction(), event.getEntity(), event.getEntityId());
        } catch (Exception e) {
            log.error("Failed to publish AuditLogEvent: {}", e.getMessage(), e);
        }
    }
}
