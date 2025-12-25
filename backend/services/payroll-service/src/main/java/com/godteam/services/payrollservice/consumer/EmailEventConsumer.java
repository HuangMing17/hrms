package com.godteam.services.payrollservice.consumer;

import com.godteam.services.payrollservice.dto.email.SendEmailRequest;
import com.godteam.services.payrollservice.dto.email.SendEmailResponse;
import com.godteam.services.payrollservice.event.PayslipEmailRequestedEvent;
import com.godteam.services.payrollservice.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Consumer for email events from RabbitMQ
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EmailEventConsumer {

    private final EmailService emailService;

    @RabbitListener(queues = "email.payslip.queue")
    public void handlePayslipEmailRequested(PayslipEmailRequestedEvent event) {
        log.info("Received PayslipEmailRequestedEvent: payrollId={}, employeeId={}",
                event.getPayrollId(), event.getEmployeeId());

        try {
            SendEmailRequest emailRequest = new SendEmailRequest();
            emailRequest.setPayrollId(event.getPayrollId());
            emailRequest.setSentBy(event.getSentBy());
            emailRequest.setCustomSubject(event.getCustomSubject());
            emailRequest.setCustomMessage(event.getCustomMessage());

            SendEmailResponse emailResponse = emailService.sendPayslipEmail(emailRequest);

            if (emailResponse.isAllSuccess()) {
                log.info("Payslip email sent successfully for payroll: {}", event.getPayrollId());
            } else {
                log.warn("Failed to send payslip email for payroll: {}. Error: {}",
                        event.getPayrollId(), emailResponse.getMessage());
            }
        } catch (Exception e) {
            log.error("Error processing PayslipEmailRequestedEvent for payroll {}: {}",
                    event.getPayrollId(), e.getMessage(), e);
            throw e; // Re-throw to trigger retry mechanism
        }
    }
}

