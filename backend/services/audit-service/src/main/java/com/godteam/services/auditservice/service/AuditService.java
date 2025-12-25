package com.godteam.services.auditservice.service;

import com.godteam.services.auditservice.dto.request.CreateAuditLogRequest;
import com.godteam.services.auditservice.dto.response.AuditLogResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;

public interface AuditService {

    AuditLogResponse create(CreateAuditLogRequest request);

    AuditLogResponse getById(Long id);

    Page<AuditLogResponse> getByUser(Long userId, Pageable pageable);

    Page<AuditLogResponse> getByEntity(String entity, Long entityId, Pageable pageable);

    Page<AuditLogResponse> search(String action, Long userId, String entity, Long entityId,
                                  LocalDateTime from, LocalDateTime to, Pageable pageable);
}
