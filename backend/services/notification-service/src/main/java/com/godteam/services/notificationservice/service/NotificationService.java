package com.godteam.services.notificationservice.service;

import com.godteam.services.notificationservice.dto.request.CreateNotificationRequest;
import com.godteam.services.notificationservice.dto.response.NotificationResponse;
import com.godteam.services.notificationservice.enums.NotificationType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;

public interface NotificationService {

    NotificationResponse create(CreateNotificationRequest request);

    NotificationResponse markAsRead(Long id);

    void delete(Long id);

    NotificationResponse getById(Long id);

    Page<NotificationResponse> getByRecipient(Long recipientId, Pageable pageable);

    Page<NotificationResponse> getUnreadByRecipient(Long recipientId, Pageable pageable);

    Page<NotificationResponse> getByRecipientAndType(Long recipientId, NotificationType type, Pageable pageable);

    Page<NotificationResponse> search(LocalDateTime from, LocalDateTime to, Pageable pageable);
}
