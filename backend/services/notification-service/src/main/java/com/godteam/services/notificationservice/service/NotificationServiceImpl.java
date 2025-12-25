package com.godteam.services.notificationservice.service;

import com.godteam.services.notificationservice.dto.request.CreateNotificationRequest;
import com.godteam.services.notificationservice.dto.response.NotificationResponse;
import com.godteam.services.notificationservice.entity.Notification;
import com.godteam.services.notificationservice.enums.NotificationType;
import com.godteam.services.notificationservice.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;

    @Override
    @Transactional
    public NotificationResponse create(CreateNotificationRequest request) {
        Notification notification = Notification.builder()
                .recipientId(request.getRecipientId())
                .title(request.getTitle())
                .message(request.getMessage())
                .type(request.getType())
                .relatedEntity(request.getRelatedEntity())
                .relatedEntityId(request.getRelatedEntityId())
                .isRead(false)
                .build();
        notification = notificationRepository.save(notification);
        return mapToResponse(notification);
    }

    @Override
    @Transactional
    public NotificationResponse markAsRead(Long id) {
        Notification n = notificationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Notification not found: " + id));
        if (n.isDeleted()) {
            throw new RuntimeException("Notification has been deleted");
        }
        if (!Boolean.TRUE.equals(n.getIsRead())) {
            n.setIsRead(true);
            n.setReadAt(LocalDateTime.now());
            n = notificationRepository.save(n);
        }
        return mapToResponse(n);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Notification n = notificationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Notification not found: " + id));
        if (n.isDeleted()) return;
        n.softDelete();
        notificationRepository.save(n);
    }

    @Override
    @Transactional(readOnly = true)
    public NotificationResponse getById(Long id) {
        Notification n = notificationRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Notification not found: " + id));
        if (n.isDeleted()) {
            throw new RuntimeException("Notification has been deleted");
        }
        return mapToResponse(n);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<NotificationResponse> getByRecipient(Long recipientId, Pageable pageable) {
        return notificationRepository.findByRecipient(recipientId, pageable).map(this::mapToResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<NotificationResponse> getUnreadByRecipient(Long recipientId, Pageable pageable) {
        return notificationRepository.findUnreadByRecipient(recipientId, pageable).map(this::mapToResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<NotificationResponse> getByRecipientAndType(Long recipientId, NotificationType type, Pageable pageable) {
        return notificationRepository.findByRecipientAndType(recipientId, type, pageable).map(this::mapToResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<NotificationResponse> search(LocalDateTime from, LocalDateTime to, Pageable pageable) {
        // Xử lý null để tránh lỗi PostgreSQL "could not determine data type of parameter"
        // Nếu cả from và to đều null, trả về tất cả notifications (không bị xóa)
        if (from == null && to == null) {
            return notificationRepository.findAllNotDeleted(pageable).map(this::mapToResponse);
        }
        
        // Nếu chỉ có from, sử dụng query với from
        if (from != null && to == null) {
            return notificationRepository.findByCreatedAtGreaterThanEqual(from, pageable).map(this::mapToResponse);
        }
        
        // Nếu chỉ có to, sử dụng query với to
        if (from == null && to != null) {
            return notificationRepository.findByCreatedAtLessThanEqual(to, pageable).map(this::mapToResponse);
        }
        
        // Nếu cả hai đều có giá trị, sử dụng query với cả hai
        return notificationRepository.findByCreatedAtBetween(from, to, pageable).map(this::mapToResponse);
    }

    private NotificationResponse mapToResponse(Notification n) {
        return NotificationResponse.builder()
                .id(n.getId())
                .recipientId(n.getRecipientId())
                .title(n.getTitle())
                .message(n.getMessage())
                .type(n.getType())
                .isRead(n.getIsRead())
                .relatedEntity(n.getRelatedEntity())
                .relatedEntityId(n.getRelatedEntityId())
                .readAt(n.getReadAt())
                .createdAt(n.getCreatedAt())
                .updatedAt(n.getUpdatedAt())
                .build();
    }
}
