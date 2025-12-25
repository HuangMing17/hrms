package com.godteam.services.payrollservice.service;

import com.godteam.services.payrollservice.config.RabbitMQConfig;
import com.godteam.services.payrollservice.event.AuditLogEvent;
import com.godteam.services.payrollservice.event.PayslipEmailRequestedEvent;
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

    public void publishPayslipEmailRequested(PayslipEmailRequestedEvent event) {
        try {
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.EMAIL_EXCHANGE,
                    RabbitMQConfig.PAYSLIP_EMAIL_ROUTING_KEY,
                    event);
            log.info("Published PayslipEmailRequestedEvent: payrollId={}, employeeId={}",
                    event.getPayrollId(), event.getEmployeeId());
        } catch (Exception e) {
            log.error("Failed to publish PayslipEmailRequestedEvent: {}", e.getMessage(), e);
            // Don't throw - event publishing failure shouldn't break business logic
        }
    }

    public void publishAuditLog(AuditLogEvent event) {
        try {
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.AUDIT_EXCHANGE,
                    RabbitMQConfig.AUDIT_PAYROLL_ROUTING_KEY,
                    event);
            log.debug("Published AuditLogEvent: action={}, entity={}, entityId={}",
                    event.getAction(), event.getEntity(), event.getEntityId());
        } catch (Exception e) {
            log.error("Failed to publish AuditLogEvent: {}", e.getMessage(), e);
        }
    }
}
