package com.godteam.services.auditservice.controller;

import com.godteam.services.auditservice.dto.request.CreateAuditLogRequest;
import com.godteam.services.auditservice.dto.response.ApiResponse;
import com.godteam.services.auditservice.dto.response.AuditLogResponse;
import com.godteam.services.auditservice.service.AuditService;
import com.godteam.services.auditservice.util.RequestIdGenerator;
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
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/audit-logs")
@RequiredArgsConstructor
public class AuditController {

    private final AuditService auditService;

    @PostMapping
    public ResponseEntity<ApiResponse<AuditLogResponse>> create(
            @Valid @RequestBody CreateAuditLogRequest request,
            HttpServletRequest httpRequest) {
        String requestId = RequestIdGenerator.generate();
        AuditLogResponse response = auditService.create(request);
        ApiResponse<AuditLogResponse> api = ApiResponse.success(response, "Audit log created successfully",
                HttpStatus.CREATED.value());
        api.setRequestId(requestId);
        api.setPath(httpRequest.getRequestURI());
        return ResponseEntity.status(HttpStatus.CREATED).body(api);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<AuditLogResponse>> getById(
            @PathVariable("id") Long id,
            HttpServletRequest httpRequest) {
        String requestId = RequestIdGenerator.generate();
        AuditLogResponse response = auditService.getById(id);
        ApiResponse<AuditLogResponse> api = ApiResponse.success(response, "Audit log retrieved successfully");
        api.setRequestId(requestId);
        api.setPath(httpRequest.getRequestURI());
        return ResponseEntity.ok(api);
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<ApiResponse<Page<AuditLogResponse>>> getByUser(
            @PathVariable("userId") Long userId,
            @RequestParam(value = "page", defaultValue = "0") Integer page,
            @RequestParam(value = "size", defaultValue = "20") Integer size,
            HttpServletRequest httpRequest) {
        String requestId = RequestIdGenerator.generate();
        Pageable pageable = PageRequest.of(page, size, Sort.by("occurredAt").descending());
        Page<AuditLogResponse> response = auditService.getByUser(userId, pageable);
        ApiResponse<Page<AuditLogResponse>> api = ApiResponse.success(response, "Audit logs retrieved successfully");
        api.setRequestId(requestId);
        api.setPath(httpRequest.getRequestURI());
        return ResponseEntity.ok(api);
    }

    @GetMapping("/entity/{entity}/{entityId}")
    public ResponseEntity<ApiResponse<Page<AuditLogResponse>>> getByEntity(
            @PathVariable("entity") String entity,
            @PathVariable("entityId") Long entityId,
            @RequestParam(value = "page", defaultValue = "0") Integer page,
            @RequestParam(value = "size", defaultValue = "20") Integer size,
            HttpServletRequest httpRequest) {
        String requestId = RequestIdGenerator.generate();
        Pageable pageable = PageRequest.of(page, size, Sort.by("occurredAt").descending());
        Page<AuditLogResponse> response = auditService.getByEntity(entity, entityId, pageable);
        ApiResponse<Page<AuditLogResponse>> api = ApiResponse.success(response, "Audit logs retrieved successfully");
        api.setRequestId(requestId);
        api.setPath(httpRequest.getRequestURI());
        return ResponseEntity.ok(api);
    }

    @GetMapping("/search")
    public ResponseEntity<ApiResponse<Page<AuditLogResponse>>> search(
            @RequestParam(value = "action", required = false) String action,
            @RequestParam(value = "userId", required = false) Long userId,
            @RequestParam(value = "entity", required = false) String entity,
            @RequestParam(value = "entityId", required = false) Long entityId,
            @RequestParam(value = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(value = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(value = "page", defaultValue = "0") Integer page,
            @RequestParam(value = "size", defaultValue = "20") Integer size,
            HttpServletRequest httpRequest) {
        String requestId = RequestIdGenerator.generate();
        Pageable pageable = PageRequest.of(page, size, Sort.by("occurredAt").descending());
        Page<AuditLogResponse> response = auditService.search(action, userId, entity, entityId, from, to, pageable);
        ApiResponse<Page<AuditLogResponse>> api = ApiResponse.success(response, "Audit logs retrieved successfully");
        api.setRequestId(requestId);
        api.setPath(httpRequest.getRequestURI());
        return ResponseEntity.ok(api);
    }

    @GetMapping("/stats/daily")
    public ResponseEntity<ApiResponse<Map<String, Object>>> dailyStats(
            @RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam("to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            HttpServletRequest httpRequest) {
        String requestId = RequestIdGenerator.generate();
        // Placeholder for client usage; real aggregation via repository is available
        Map<String, Object> data = new HashMap<>();
        data.put("from", from);
        data.put("to", to);
        ApiResponse<Map<String, Object>> api = ApiResponse.success(data, "Daily stats endpoint ready");
        api.setRequestId(requestId);
        api.setPath(httpRequest.getRequestURI());
        return ResponseEntity.ok(api);
    }
}
