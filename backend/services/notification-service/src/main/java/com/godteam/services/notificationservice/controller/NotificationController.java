package com.godteam.services.notificationservice.controller;

import com.godteam.services.notificationservice.dto.request.CreateNotificationRequest;
import com.godteam.services.notificationservice.dto.response.ApiResponse;
import com.godteam.services.notificationservice.dto.response.NotificationResponse;
import com.godteam.services.notificationservice.enums.NotificationType;
import com.godteam.services.notificationservice.service.NotificationService;
import com.godteam.services.notificationservice.util.RequestIdGenerator;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@Slf4j
@RestController
@RequestMapping("/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @PostMapping
    public ResponseEntity<ApiResponse<NotificationResponse>> create(
            @Valid @RequestBody CreateNotificationRequest request,
            HttpServletRequest httpRequest) {
        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Creating notification for recipient: {}", requestId, request.getRecipientId());
        NotificationResponse response = notificationService.create(request);
        ApiResponse<NotificationResponse> api = ApiResponse.success(response, "Notification created successfully",
                HttpStatus.CREATED.value());
        api.setRequestId(requestId);
        api.setPath(httpRequest.getRequestURI());
        return ResponseEntity.status(HttpStatus.CREATED).body(api);
    }

    @PostMapping("/{id}/read")
    public ResponseEntity<ApiResponse<NotificationResponse>> markAsRead(
            @PathVariable("id") Long id,
            HttpServletRequest httpRequest) {
        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Marking notification as read: {}", requestId, id);
        NotificationResponse response = notificationService.markAsRead(id);
        ApiResponse<NotificationResponse> api = ApiResponse.success(response, "Notification marked as read");
        api.setRequestId(requestId);
        api.setPath(httpRequest.getRequestURI());
        return ResponseEntity.ok(api);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<NotificationResponse>> getById(
            @PathVariable("id") Long id,
            HttpServletRequest httpRequest) {
        String requestId = RequestIdGenerator.generate();
        NotificationResponse response = notificationService.getById(id);
        ApiResponse<NotificationResponse> api = ApiResponse.success(response, "Notification retrieved successfully");
        api.setRequestId(requestId);
        api.setPath(httpRequest.getRequestURI());
        return ResponseEntity.ok(api);
    }

    @GetMapping("/recipient/{recipientId}")
    public ResponseEntity<ApiResponse<Page<NotificationResponse>>> getByRecipient(
            @PathVariable("recipientId") Long recipientId,
            @RequestParam(value = "page", defaultValue = "0") Integer page,
            @RequestParam(value = "size", defaultValue = "20") Integer size,
            HttpServletRequest httpRequest) {
        String requestId = RequestIdGenerator.generate();
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<NotificationResponse> response = notificationService.getByRecipient(recipientId, pageable);
        ApiResponse<Page<NotificationResponse>> api = ApiResponse.success(response,
                "Notifications retrieved successfully");
        api.setRequestId(requestId);
        api.setPath(httpRequest.getRequestURI());
        return ResponseEntity.ok(api);
    }

    @GetMapping("/recipient/{recipientId}/unread")
    public ResponseEntity<ApiResponse<Page<NotificationResponse>>> getUnreadByRecipient(
            @PathVariable("recipientId") Long recipientId,
            @RequestParam(value = "page", defaultValue = "0") Integer page,
            @RequestParam(value = "size", defaultValue = "20") Integer size,
            HttpServletRequest httpRequest) {
        String requestId = RequestIdGenerator.generate();
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<NotificationResponse> response = notificationService.getUnreadByRecipient(recipientId, pageable);
        ApiResponse<Page<NotificationResponse>> api = ApiResponse.success(response,
                "Unread notifications retrieved successfully");
        api.setRequestId(requestId);
        api.setPath(httpRequest.getRequestURI());
        return ResponseEntity.ok(api);
    }

    @GetMapping("/recipient/{recipientId}/type/{type}")
    public ResponseEntity<ApiResponse<Page<NotificationResponse>>> getByRecipientAndType(
            @PathVariable("recipientId") Long recipientId,
            @PathVariable("type") NotificationType type,
            @RequestParam(value = "page", defaultValue = "0") Integer page,
            @RequestParam(value = "size", defaultValue = "20") Integer size,
            HttpServletRequest httpRequest) {
        String requestId = RequestIdGenerator.generate();
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<NotificationResponse> response = notificationService.getByRecipientAndType(recipientId, type, pageable);
        ApiResponse<Page<NotificationResponse>> api = ApiResponse.success(response,
                "Notifications retrieved successfully");
        api.setRequestId(requestId);
        api.setPath(httpRequest.getRequestURI());
        return ResponseEntity.ok(api);
    }

    @GetMapping("/search")
    public ResponseEntity<ApiResponse<Page<NotificationResponse>>> search(
            @RequestParam(value = "from", required = false) LocalDateTime from,
            @RequestParam(value = "to", required = false) LocalDateTime to,
            @RequestParam(value = "page", defaultValue = "0") Integer page,
            @RequestParam(value = "size", defaultValue = "20") Integer size,
            HttpServletRequest httpRequest) {
        String requestId = RequestIdGenerator.generate();
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<NotificationResponse> response = notificationService.search(from, to, pageable);
        ApiResponse<Page<NotificationResponse>> api = ApiResponse.success(response,
                "Notifications retrieved successfully");
        api.setRequestId(requestId);
        api.setPath(httpRequest.getRequestURI());
        return ResponseEntity.ok(api);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Object>> delete(
            @PathVariable("id") Long id,
            HttpServletRequest httpRequest) {
        String requestId = RequestIdGenerator.generate();
        notificationService.delete(id);
        ApiResponse<Object> api = ApiResponse.success(null, "Notification deleted successfully");
        api.setRequestId(requestId);
        api.setPath(httpRequest.getRequestURI());
        return ResponseEntity.ok(api);
    }
}
