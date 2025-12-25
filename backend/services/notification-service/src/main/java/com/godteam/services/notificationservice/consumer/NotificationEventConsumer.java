package com.godteam.services.notificationservice.consumer;

import com.godteam.services.notificationservice.client.EmployeeServiceClient;
import com.godteam.services.notificationservice.config.RabbitMQConfig;
import com.godteam.services.notificationservice.dto.request.CreateNotificationRequest;
import com.godteam.services.notificationservice.enums.NotificationType;
import com.godteam.services.notificationservice.event.*;
import com.godteam.services.notificationservice.service.EmailService;
import com.godteam.services.notificationservice.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.time.format.DateTimeFormatter;
import java.util.Map;

/**
 * Consumer for notification events from RabbitMQ
 * Handles both in-app notifications and email sending
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationEventConsumer {

    private final NotificationService notificationService;
    private final EmailService emailService;
    private final EmployeeServiceClient employeeServiceClient;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @RabbitListener(queues = RabbitMQConfig.LEAVE_APPROVED_QUEUE)
    public void handleLeaveRequestApproved(LeaveRequestApprovedEvent event) {
        log.info("========================================");
        log.info("RECEIVED LeaveRequestApprovedEvent");
        log.info("LeaveRequestId: {}", event.getLeaveRequestId());
        log.info("EmployeeId: {}", event.getEmployeeId());
        log.info("EmployeeName: {}", event.getEmployeeName());
        log.info("EmployeeEmail: {}", event.getEmployeeEmail());
        log.info("========================================");

        try {
            // 1. Create in-app notification
            CreateNotificationRequest request = CreateNotificationRequest.builder()
                    .recipientId(event.getEmployeeId())
                    .title("Đơn nghỉ phép đã được duyệt")
                    .message(String.format(
                            "Đơn xin nghỉ phép %s từ %s đến %s (%d ngày) đã được duyệt bởi quản lý.%s",
                            event.getLeaveType() != null ? event.getLeaveType() : "",
                            event.getStartDate(),
                            event.getEndDate(),
                            event.getTotalDays() != null ? event.getTotalDays() : 0,
                            event.getApproverComments() != null && !event.getApproverComments().isEmpty()
                                    ? "\nGhi chú: " + event.getApproverComments()
                                    : ""))
                    .type(NotificationType.SUCCESS)
                    .relatedEntity("LeaveRequest")
                    .relatedEntityId(event.getLeaveRequestId())
                    .build();

            notificationService.create(request);
            log.info("Notification created for leave request approved: {}", event.getLeaveRequestId());

            // 2. Send email (if employee email is available)
            try {
                String employeeEmail = event.getEmployeeEmail();
                String employeeName = event.getEmployeeName();

                // If email not in event, fetch from employee service
                if (employeeEmail == null || employeeEmail.isEmpty()) {
                    Map<String, String> employeeInfo = employeeServiceClient.getEmployeeFullInfo(event.getEmployeeId());
                    if (employeeInfo != null) {
                        employeeEmail = employeeInfo.get("email");
                        if (employeeName == null || employeeName.isEmpty()) {
                            employeeName = employeeInfo.get("employeeName");
                        }
                    }
                }

                if (employeeEmail != null && !employeeEmail.isEmpty()) {
                    String subject = "Đơn nghỉ phép đã được duyệt";
                    String htmlContent = emailService.generateLeaveApprovedEmailTemplate(
                            employeeName != null ? employeeName : "Nhân viên",
                            event.getLeaveType(),
                            event.getStartDate() != null ? event.getStartDate().format(DATE_FORMATTER) : "",
                            event.getEndDate() != null ? event.getEndDate().format(DATE_FORMATTER) : "",
                            event.getTotalDays(),
                            event.getApproverComments());

                    emailService.sendHtmlEmail(employeeEmail, employeeName != null ? employeeName : "Nhân viên",
                            subject, htmlContent);
                    log.info("Email sent for leave request approved: {}", event.getLeaveRequestId());
                } else {
                    log.warn("Employee email not available for leave request approved: employeeId={}",
                            event.getEmployeeId());
                }
            } catch (Exception e) {
                // Don't fail notification if email fails
                log.error("Failed to send email for LeaveRequestApprovedEvent: {}", e.getMessage(), e);
            }
        } catch (Exception e) {
            log.error("Failed to create notification for LeaveRequestApprovedEvent: {}", e.getMessage(), e);
            throw e; // Re-throw to trigger retry mechanism
        }
    }

    @RabbitListener(queues = RabbitMQConfig.LEAVE_REJECTED_QUEUE)
    public void handleLeaveRequestRejected(LeaveRequestRejectedEvent event) {
        log.info("========================================");
        log.info("RECEIVED LeaveRequestRejectedEvent");
        log.info("LeaveRequestId: {}", event.getLeaveRequestId());
        log.info("EmployeeId: {}", event.getEmployeeId());
        log.info("EmployeeName: {}", event.getEmployeeName());
        log.info("EmployeeEmail: {}", event.getEmployeeEmail());
        log.info("========================================");

        try {
            // 1. Create in-app notification
            CreateNotificationRequest request = CreateNotificationRequest.builder()
                    .recipientId(event.getEmployeeId())
                    .title("Đơn nghỉ phép đã bị từ chối")
                    .message(String.format(
                            "Đơn xin nghỉ phép %s từ %s đến %s đã bị từ chối.%s",
                            event.getLeaveType() != null ? event.getLeaveType() : "",
                            event.getStartDate(),
                            event.getEndDate(),
                            event.getRejectionReason() != null && !event.getRejectionReason().isEmpty()
                                    ? "\nLý do: " + event.getRejectionReason()
                                    : ""))
                    .type(NotificationType.WARNING)
                    .relatedEntity("LeaveRequest")
                    .relatedEntityId(event.getLeaveRequestId())
                    .build();

            notificationService.create(request);
            log.info("Notification created for leave request rejected: {}", event.getLeaveRequestId());

            // 2. Send email (if employee email is available)
            try {
                String employeeEmail = event.getEmployeeEmail();
                String employeeName = event.getEmployeeName();

                // If email not in event, fetch from employee service
                if (employeeEmail == null || employeeEmail.isEmpty()) {
                    Map<String, String> employeeInfo = employeeServiceClient.getEmployeeFullInfo(event.getEmployeeId());
                    if (employeeInfo != null) {
                        employeeEmail = employeeInfo.get("email");
                        if (employeeName == null || employeeName.isEmpty()) {
                            employeeName = employeeInfo.get("employeeName");
                        }
                    }
                }

                if (employeeEmail != null && !employeeEmail.isEmpty()) {
                    String subject = "Đơn nghỉ phép đã bị từ chối";
                    String htmlContent = emailService.generateLeaveRejectedEmailTemplate(
                            employeeName != null ? employeeName : "Nhân viên",
                            event.getLeaveType(),
                            event.getStartDate() != null ? event.getStartDate().format(DATE_FORMATTER) : "",
                            event.getEndDate() != null ? event.getEndDate().format(DATE_FORMATTER) : "",
                            event.getRejectionReason());

                    emailService.sendHtmlEmail(employeeEmail, employeeName != null ? employeeName : "Nhân viên",
                            subject, htmlContent);
                    log.info("Email sent for leave request rejected: {}", event.getLeaveRequestId());
                } else {
                    log.warn("Employee email not available for leave request rejected: employeeId={}",
                            event.getEmployeeId());
                }
            } catch (Exception e) {
                // Don't fail notification if email fails
                log.error("Failed to send email for LeaveRequestRejectedEvent: {}", e.getMessage(), e);
            }
        } catch (Exception e) {
            log.error("Failed to create notification for LeaveRequestRejectedEvent: {}", e.getMessage(), e);
            throw e;
        }
    }

    @RabbitListener(queues = RabbitMQConfig.LEAVE_CREATED_QUEUE)
    public void handleLeaveRequestCreated(LeaveRequestCreatedEvent event) {
        log.info("Received LeaveRequestCreatedEvent: leaveRequestId={}, employeeId={}",
                event.getLeaveRequestId(), event.getEmployeeId());

        try {
            // Notify manager/HR (for now, we'll notify the employee's manager)
            // In a real system, you would fetch the manager ID from employee service
            // For now, we'll create a notification for the employee themselves as a
            // confirmation
            CreateNotificationRequest request = CreateNotificationRequest.builder()
                    .recipientId(event.getEmployeeId())
                    .title("Đơn nghỉ phép đã được tạo")
                    .message(String.format(
                            "Đơn xin nghỉ phép %s từ %s đến %s (%d ngày) đã được tạo và đang chờ phê duyệt.",
                            event.getLeaveType() != null ? event.getLeaveType() : "",
                            event.getStartDate(),
                            event.getEndDate(),
                            event.getTotalDays() != null ? event.getTotalDays() : 0))
                    .type(NotificationType.INFO)
                    .relatedEntity("LeaveRequest")
                    .relatedEntityId(event.getLeaveRequestId())
                    .build();

            notificationService.create(request);
            log.info("Notification created for leave request created: {}", event.getLeaveRequestId());
        } catch (Exception e) {
            log.error("Failed to create notification for LeaveRequestCreatedEvent: {}", e.getMessage(), e);
            throw e;
        }
    }

    @RabbitListener(queues = RabbitMQConfig.EMPLOYEE_CREATED_QUEUE)
    public void handleEmployeeCreated(EmployeeCreatedEvent event) {
        log.info("Received EmployeeCreatedEvent: employeeId={}", event.getEmployeeId());

        try {
            // Notify HR/Admin (createdBy user)
            if (event.getCreatedBy() != null) {
                CreateNotificationRequest request = CreateNotificationRequest.builder()
                        .recipientId(event.getCreatedBy())
                        .title("Nhân viên mới đã được tạo")
                        .message(String.format(
                                "Nhân viên mới %s (%s) đã được thêm vào hệ thống.",
                                event.getFullName() != null ? event.getFullName() : "",
                                event.getEmployeeCode() != null ? event.getEmployeeCode() : ""))
                        .type(NotificationType.INFO)
                        .relatedEntity("Employee")
                        .relatedEntityId(event.getEmployeeId())
                        .build();

                notificationService.create(request);
                log.info("Notification created for employee created: {}", event.getEmployeeId());
            }
        } catch (Exception e) {
            log.error("Failed to create notification for EmployeeCreatedEvent: {}", e.getMessage(), e);
            throw e;
        }
    }

    @RabbitListener(queues = RabbitMQConfig.EMPLOYEE_UPDATED_QUEUE)
    public void handleEmployeeUpdated(EmployeeUpdatedEvent event) {
        log.info("Received EmployeeUpdatedEvent: employeeId={}", event.getEmployeeId());

        try {
            // Notify the employee and the updater
            if (event.getUpdatedBy() != null && !event.getUpdatedBy().equals(event.getEmployeeId())) {
                // Notify updater
                CreateNotificationRequest updaterRequest = CreateNotificationRequest.builder()
                        .recipientId(event.getUpdatedBy())
                        .title("Cập nhật thông tin nhân viên")
                        .message(String.format(
                                "Thông tin nhân viên %s (%s) đã được cập nhật.%s",
                                event.getFullName() != null ? event.getFullName() : "",
                                event.getEmployeeCode() != null ? event.getEmployeeCode() : "",
                                event.getChangeDescription() != null && !event.getChangeDescription().isEmpty()
                                        ? "\nThay đổi: " + event.getChangeDescription()
                                        : ""))
                        .type(NotificationType.INFO)
                        .relatedEntity("Employee")
                        .relatedEntityId(event.getEmployeeId())
                        .build();

                notificationService.create(updaterRequest);
            }

            // Notify employee
            CreateNotificationRequest employeeRequest = CreateNotificationRequest.builder()
                    .recipientId(event.getEmployeeId())
                    .title("Thông tin của bạn đã được cập nhật")
                    .message(String.format(
                            "Thông tin cá nhân của bạn đã được cập nhật trong hệ thống.%s",
                            event.getChangeDescription() != null && !event.getChangeDescription().isEmpty()
                                    ? "\nThay đổi: " + event.getChangeDescription()
                                    : ""))
                    .type(NotificationType.INFO)
                    .relatedEntity("Employee")
                    .relatedEntityId(event.getEmployeeId())
                    .build();

            notificationService.create(employeeRequest);
            log.info("Notification created for employee updated: {}", event.getEmployeeId());
        } catch (Exception e) {
            log.error("Failed to create notification for EmployeeUpdatedEvent: {}", e.getMessage(), e);
            throw e;
        }
    }
}
