package com.godteam.services.auditservice.service;

import com.godteam.services.auditservice.dto.request.CreateAuditLogRequest;
import com.godteam.services.auditservice.dto.response.AuditLogResponse;
import com.godteam.services.auditservice.entity.AuditLog;
import com.godteam.services.auditservice.repository.AuditLogRepository;
import com.godteam.services.auditservice.specification.AuditLogSpecification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditServiceImpl implements AuditService {

    private final AuditLogRepository auditLogRepository;

    @Override
    @Transactional
    public AuditLogResponse create(CreateAuditLogRequest request) {
        AuditLog logEntity = AuditLog.builder()
                .action(request.getAction())
                .entity(request.getEntity())
                .entityId(request.getEntityId())
                .userId(request.getUserId())
                .username(request.getUsername())
                .ipAddress(request.getIpAddress())
                .userAgent(request.getUserAgent())
                .requestId(request.getRequestId())
                .details(request.getDetails())
                .occurredAt(LocalDateTime.now())
                .build();
        logEntity = auditLogRepository.save(logEntity);
        return mapToResponse(logEntity);
    }

    @Override
    @Transactional(readOnly = true)
    public AuditLogResponse getById(Long id) {
        AuditLog a = auditLogRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Audit log not found: " + id));
        if (a.isDeleted())
            throw new RuntimeException("Audit log has been deleted");
        return mapToResponse(a);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AuditLogResponse> getByUser(Long userId, Pageable pageable) {
        return auditLogRepository.findByUserId(userId, pageable).map(this::mapToResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AuditLogResponse> getByEntity(String entity, Long entityId, Pageable pageable) {
        return auditLogRepository.findByEntity(entity, entityId, pageable).map(this::mapToResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AuditLogResponse> search(String action, Long userId, String entity, Long entityId,
            LocalDateTime from, LocalDateTime to, Pageable pageable) {
        // Use Specification API to handle NULL parameters dynamically
        Specification<AuditLog> spec = AuditLogSpecification.search(action, userId, entity, entityId, from, to);
        return auditLogRepository.findAll(spec, pageable)
                .map(this::mapToResponse);
    }

    private AuditLogResponse mapToResponse(AuditLog a) {
        return AuditLogResponse.builder()
                .id(a.getId())
                .action(a.getAction())
                .entity(a.getEntity())
                .entityId(a.getEntityId())
                .userId(a.getUserId())
                .username(a.getUsername())
                .ipAddress(a.getIpAddress())
                .userAgent(a.getUserAgent())
                .requestId(a.getRequestId())
                .details(a.getDetails())
                .occurredAt(a.getOccurredAt())
                .createdAt(a.getCreatedAt())
                .updatedAt(a.getUpdatedAt())
                .build();
    }
}
