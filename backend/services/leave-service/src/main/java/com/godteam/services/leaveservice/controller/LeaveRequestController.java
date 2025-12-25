package com.godteam.services.leaveservice.controller;

import com.godteam.services.leaveservice.dto.request.ApproveLeaveRequest;
import com.godteam.services.leaveservice.dto.request.CreateLeaveRequest;
import com.godteam.services.leaveservice.dto.response.ApiResponse;
import com.godteam.services.leaveservice.dto.response.LeaveBalanceResponse;
import com.godteam.services.leaveservice.dto.response.LeaveRequestResponse;
import com.godteam.services.leaveservice.enums.LeaveStatus;
import com.godteam.services.leaveservice.event.AuditLogEvent;
import com.godteam.services.leaveservice.service.EventPublisherService;
import com.godteam.services.leaveservice.service.LeaveRequestService;
import com.godteam.services.leaveservice.util.JwtUtil;
import com.godteam.services.leaveservice.util.RequestIdGenerator;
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

import java.util.List;

/**
 * REST Controller cho Leave Request endpoints
 * Tất cả responses đều trả về format chuẩn ApiResponse
 */
@Slf4j
@RestController
@RequestMapping("/leave-requests")
@RequiredArgsConstructor
public class LeaveRequestController {

    private final LeaveRequestService leaveRequestService;
    private final JwtUtil jwtUtil;
    private final EventPublisherService eventPublisherService;

    /**
     * Tạo đơn xin nghỉ phép
     * POST /leave-requests/employee/{employeeId}
     */
    @PostMapping("/employee/{employeeId}")
    public ResponseEntity<ApiResponse<LeaveRequestResponse>> createLeaveRequest(
            @PathVariable("employeeId") Long employeeId,
            @Valid @RequestBody CreateLeaveRequest request,
            HttpServletRequest httpRequest) {

        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Creating leave request for employee: {}", requestId, employeeId);

        LeaveRequestResponse response = leaveRequestService.createLeaveRequest(employeeId, request);
        ApiResponse<LeaveRequestResponse> apiResponse = ApiResponse.success(
                response,
                "Leave request created successfully",
                HttpStatus.CREATED.value());
        apiResponse.setRequestId(requestId);
        apiResponse.setPath(httpRequest.getRequestURI());

        // Publish audit log event
        try {
            String authHeader = httpRequest.getHeader("Authorization");
            Long userId = null;
            String username = "System";
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                String token = authHeader.substring(7);
                userId = jwtUtil.getUserIdFromToken(token);
                username = jwtUtil.getUsernameFromToken(token);
            }
            String ipAddress = getClientIpAddress(httpRequest);
            String userAgent = httpRequest.getHeader("User-Agent");

            AuditLogEvent auditEvent = AuditLogEvent.builder()
                    .action("CREATE_LEAVE_REQUEST")
                    .entity("LeaveRequest")
                    .entityId(response.getId())
                    .userId(userId)
                    .username(username != null ? username : "System")
                    .details(String.format("Created leave request: ID=%d, Employee=%d, Days=%d",
                            response.getId(), employeeId, response.getTotalDays()))
                    .requestId(requestId)
                    .ipAddress(ipAddress)
                    .userAgent(userAgent)
                    .build();
            eventPublisherService.publishAuditLog(auditEvent);
        } catch (Exception e) {
            log.warn("Failed to publish audit log: {}", e.getMessage());
        }

        return ResponseEntity.status(HttpStatus.CREATED).body(apiResponse);
    }

    /**
     * Internal endpoint: Tạo đơn xin nghỉ phép (không cần authentication)
     * POST /leave-requests/internal/employee/{employeeId}
     * Dùng cho service-to-service calls (ví dụ: Notification Service)
     */
    @PostMapping("/internal/employee/{employeeId}")
    public ResponseEntity<ApiResponse<LeaveRequestResponse>> createLeaveRequestInternal(
            @PathVariable("employeeId") Long employeeId,
            @Valid @RequestBody CreateLeaveRequest request,
            HttpServletRequest httpRequest) {

        String requestId = RequestIdGenerator.generate();
        log.debug("[RequestId: {}] Internal call - Creating leave request for employee: {}", requestId, employeeId);

        LeaveRequestResponse response = leaveRequestService.createLeaveRequest(employeeId, request);
        ApiResponse<LeaveRequestResponse> apiResponse = ApiResponse.success(
                response,
                "Leave request created successfully",
                HttpStatus.CREATED.value());
        apiResponse.setRequestId(requestId);
        apiResponse.setPath(httpRequest.getRequestURI());

        // Publish audit log event (with System user)
        try {
            AuditLogEvent auditEvent = AuditLogEvent.builder()
                    .action("CREATE_LEAVE_REQUEST")
                    .entity("LeaveRequest")
                    .entityId(response.getId())
                    .userId(null)
                    .username("System")
                    .details(String.format("Created leave request via AI Email Parser: ID=%d, Employee=%d, Days=%d",
                            response.getId(), employeeId, response.getTotalDays()))
                    .requestId(requestId)
                    .ipAddress(getClientIpAddress(httpRequest))
                    .userAgent(httpRequest.getHeader("User-Agent"))
                    .build();
            eventPublisherService.publishAuditLog(auditEvent);
        } catch (Exception e) {
            log.warn("Failed to publish audit log: {}", e.getMessage());
        }

        return ResponseEntity.status(HttpStatus.CREATED).body(apiResponse);
    }

    /**
     * Phê duyệt đơn nghỉ phép
     * POST /leave-requests/{id}/approve
     */
    @PostMapping("/{id}/approve")
    public ResponseEntity<ApiResponse<LeaveRequestResponse>> approveLeaveRequest(
            @PathVariable("id") Long id,
            @RequestParam("approverId") Long approverId,
            @Valid @RequestBody ApproveLeaveRequest request,
            HttpServletRequest httpRequest) {

        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Approving leave request: {} by approver: {}", requestId, id, approverId);

        LeaveRequestResponse response = leaveRequestService.approveLeaveRequest(id, approverId, request);
        ApiResponse<LeaveRequestResponse> apiResponse = ApiResponse.success(
                response,
                "Leave request approved successfully");
        apiResponse.setRequestId(requestId);
        apiResponse.setPath(httpRequest.getRequestURI());

        // Publish audit log event
        try {
            String authHeader = httpRequest.getHeader("Authorization");
            Long userId = approverId;
            String username = "System";
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                String token = authHeader.substring(7);
                userId = jwtUtil.getUserIdFromToken(token);
                username = jwtUtil.getUsernameFromToken(token);
            }
            String ipAddress = getClientIpAddress(httpRequest);
            String userAgent = httpRequest.getHeader("User-Agent");

            AuditLogEvent auditEvent = AuditLogEvent.builder()
                    .action("APPROVE_LEAVE_REQUEST")
                    .entity("LeaveRequest")
                    .entityId(id)
                    .userId(userId)
                    .username(username != null ? username : "System")
                    .details(String.format("Approved leave request: ID=%d, Employee=%d, Comments=%s",
                            id, response.getEmployeeId(), request.getComments()))
                    .requestId(requestId)
                    .ipAddress(ipAddress)
                    .userAgent(userAgent)
                    .build();
            eventPublisherService.publishAuditLog(auditEvent);
        } catch (Exception e) {
            log.warn("Failed to publish audit log: {}", e.getMessage());
        }

        return ResponseEntity.ok(apiResponse);
    }

    /**
     * Từ chối đơn nghỉ phép
     * POST /leave-requests/{id}/reject
     */
    @PostMapping("/{id}/reject")
    public ResponseEntity<ApiResponse<LeaveRequestResponse>> rejectLeaveRequest(
            @PathVariable("id") Long id,
            @RequestParam("approverId") Long approverId,
            @RequestParam("reason") String reason,
            HttpServletRequest httpRequest) {

        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Rejecting leave request: {} by approver: {}", requestId, id, approverId);

        LeaveRequestResponse response = leaveRequestService.rejectLeaveRequest(id, approverId, reason);
        ApiResponse<LeaveRequestResponse> apiResponse = ApiResponse.success(
                response,
                "Leave request rejected successfully");
        apiResponse.setRequestId(requestId);
        apiResponse.setPath(httpRequest.getRequestURI());

        // Publish audit log event
        try {
            String authHeader = httpRequest.getHeader("Authorization");
            Long userId = approverId;
            String username = "System";
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                String token = authHeader.substring(7);
                userId = jwtUtil.getUserIdFromToken(token);
                username = jwtUtil.getUsernameFromToken(token);
            }
            String ipAddress = getClientIpAddress(httpRequest);
            String userAgent = httpRequest.getHeader("User-Agent");

            AuditLogEvent auditEvent = AuditLogEvent.builder()
                    .action("REJECT_LEAVE_REQUEST")
                    .entity("LeaveRequest")
                    .entityId(id)
                    .userId(userId)
                    .username(username != null ? username : "System")
                    .details(String.format("Rejected leave request: ID=%d, Employee=%d, Reason=%s",
                            id, response.getEmployeeId(), reason))
                    .requestId(requestId)
                    .ipAddress(ipAddress)
                    .userAgent(userAgent)
                    .build();
            eventPublisherService.publishAuditLog(auditEvent);
        } catch (Exception e) {
            log.warn("Failed to publish audit log: {}", e.getMessage());
        }

        return ResponseEntity.ok(apiResponse);
    }

    /**
     * Hủy đơn nghỉ phép
     * POST /leave-requests/{id}/cancel
     */
    @PostMapping("/{id}/cancel")
    public ResponseEntity<ApiResponse<LeaveRequestResponse>> cancelLeaveRequest(
            @PathVariable("id") Long id,
            @RequestParam("employeeId") Long employeeId,
            HttpServletRequest httpRequest) {

        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Cancelling leave request: {} by employee: {}", requestId, id, employeeId);

        LeaveRequestResponse response = leaveRequestService.cancelLeaveRequest(id, employeeId);
        ApiResponse<LeaveRequestResponse> apiResponse = ApiResponse.success(
                response,
                "Leave request cancelled successfully");
        apiResponse.setRequestId(requestId);
        apiResponse.setPath(httpRequest.getRequestURI());

        // Publish audit log event
        try {
            String authHeader = httpRequest.getHeader("Authorization");
            Long userId = employeeId;
            String username = "System";
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                String token = authHeader.substring(7);
                userId = jwtUtil.getUserIdFromToken(token);
                username = jwtUtil.getUsernameFromToken(token);
            }
            String ipAddress = getClientIpAddress(httpRequest);
            String userAgent = httpRequest.getHeader("User-Agent");

            AuditLogEvent auditEvent = AuditLogEvent.builder()
                    .action("CANCEL_LEAVE_REQUEST")
                    .entity("LeaveRequest")
                    .entityId(id)
                    .userId(userId)
                    .username(username != null ? username : "System")
                    .details(String.format("Cancelled leave request: ID=%d, Employee=%d",
                            id, employeeId))
                    .requestId(requestId)
                    .ipAddress(ipAddress)
                    .userAgent(userAgent)
                    .build();
            eventPublisherService.publishAuditLog(auditEvent);
        } catch (Exception e) {
            log.warn("Failed to publish audit log: {}", e.getMessage());
        }

        return ResponseEntity.ok(apiResponse);
    }

    /**
     * Lấy thông tin đơn nghỉ phép theo ID
     * GET /leave-requests/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<LeaveRequestResponse>> getLeaveRequestById(
            @PathVariable("id") Long id,
            HttpServletRequest httpRequest) {

        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Getting leave request by id: {}", requestId, id);

        LeaveRequestResponse response = leaveRequestService.getLeaveRequestById(id);
        ApiResponse<LeaveRequestResponse> apiResponse = ApiResponse.success(
                response,
                "Leave request retrieved successfully");
        apiResponse.setRequestId(requestId);
        apiResponse.setPath(httpRequest.getRequestURI());

        return ResponseEntity.ok(apiResponse);
    }

    /**
     * Lấy danh sách đơn nghỉ phép của nhân viên
     * GET /leave-requests/employee/{employeeId}
     */
    @GetMapping("/employee/{employeeId}")
    public ResponseEntity<ApiResponse<Page<LeaveRequestResponse>>> getEmployeeLeaveRequests(
            @PathVariable("employeeId") Long employeeId,
            @RequestParam(value = "status", required = false) LeaveStatus status,
            @RequestParam(value = "page", defaultValue = "0") Integer page,
            @RequestParam(value = "size", defaultValue = "20") Integer size,
            HttpServletRequest httpRequest) {

        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Getting leave requests for employee: {}", requestId, employeeId);

        Pageable pageable = PageRequest.of(page, size, Sort.by("startDate").descending());
        Page<LeaveRequestResponse> response = leaveRequestService.getEmployeeLeaveRequests(employeeId, status,
                pageable);

        ApiResponse<Page<LeaveRequestResponse>> apiResponse = ApiResponse.success(
                response,
                "Leave requests retrieved successfully");
        apiResponse.setRequestId(requestId);
        apiResponse.setPath(httpRequest.getRequestURI());

        return ResponseEntity.ok(apiResponse);
    }

    /**
     * Lấy danh sách đơn nghỉ phép cần phê duyệt
     * GET /leave-requests/pending
     */
    @GetMapping("/pending")
    public ResponseEntity<ApiResponse<Page<LeaveRequestResponse>>> getPendingLeaveRequests(
            @RequestParam("managerId") Long managerId,
            @RequestParam(value = "page", defaultValue = "0") Integer page,
            @RequestParam(value = "size", defaultValue = "20") Integer size,
            HttpServletRequest httpRequest) {

        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Getting pending leave requests for manager: {}", requestId, managerId);

        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").ascending());
        Page<LeaveRequestResponse> response = leaveRequestService.getPendingLeaveRequests(managerId, pageable);

        ApiResponse<Page<LeaveRequestResponse>> apiResponse = ApiResponse.success(
                response,
                "Pending leave requests retrieved successfully");
        apiResponse.setRequestId(requestId);
        apiResponse.setPath(httpRequest.getRequestURI());

        return ResponseEntity.ok(apiResponse);
    }

    /**
     * Lấy tất cả đơn nghỉ phép (dành cho admin/HR)
     * GET /leave-requests
     */
    @GetMapping
    public ResponseEntity<ApiResponse<Page<LeaveRequestResponse>>> getAllLeaveRequests(
            @RequestParam(value = "status", required = false) LeaveStatus status,
            @RequestParam(value = "page", defaultValue = "0") Integer page,
            @RequestParam(value = "size", defaultValue = "20") Integer size,
            HttpServletRequest httpRequest) {

        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Getting all leave requests with status: {}", requestId, status);

        Pageable pageable = PageRequest.of(page, size, Sort.by("startDate").descending());
        Page<LeaveRequestResponse> response = leaveRequestService.getAllLeaveRequests(status, pageable);

        ApiResponse<Page<LeaveRequestResponse>> apiResponse = ApiResponse.success(
                response,
                "All leave requests retrieved successfully");
        apiResponse.setRequestId(requestId);
        apiResponse.setPath(httpRequest.getRequestURI());

        return ResponseEntity.ok(apiResponse);
    }

    /**
     * Lấy số dư nghỉ phép của nhân viên
     * GET /leave-requests/employee/{employeeId}/balance
     */
    @GetMapping("/employee/{employeeId}/balance")
    public ResponseEntity<ApiResponse<List<LeaveBalanceResponse>>> getEmployeeLeaveBalance(
            @PathVariable("employeeId") Long employeeId,
            @RequestParam(value = "year", defaultValue = "2025") Integer year,
            HttpServletRequest httpRequest) {

        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Getting leave balance for employee: {} year: {}", requestId, employeeId, year);

        List<LeaveBalanceResponse> response = leaveRequestService.getEmployeeLeaveBalance(employeeId, year);
        ApiResponse<List<LeaveBalanceResponse>> apiResponse = ApiResponse.success(
                response,
                "Leave balance retrieved successfully");
        apiResponse.setRequestId(requestId);
        apiResponse.setPath(httpRequest.getRequestURI());

        return ResponseEntity.ok(apiResponse);
    }

    /**
     * Cập nhật đơn nghỉ phép
     * PUT /leave-requests/{id}
     */
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<LeaveRequestResponse>> updateLeaveRequest(
            @PathVariable("id") Long id,
            @Valid @RequestBody CreateLeaveRequest request,
            HttpServletRequest httpRequest) {

        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Updating leave request: {}", requestId, id);

        LeaveRequestResponse response = leaveRequestService.updateLeaveRequest(id, request);
        ApiResponse<LeaveRequestResponse> apiResponse = ApiResponse.success(
                response,
                "Leave request updated successfully");
        apiResponse.setRequestId(requestId);
        apiResponse.setPath(httpRequest.getRequestURI());

        return ResponseEntity.ok(apiResponse);
    }

    /**
     * Xóa đơn nghỉ phép (soft delete)
     * DELETE /leave-requests/{id}
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Object>> deleteLeaveRequest(
            @PathVariable("id") Long id,
            HttpServletRequest httpRequest) {

        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Deleting leave request: {}", requestId, id);

        leaveRequestService.deleteLeaveRequest(id);
        ApiResponse<Object> apiResponse = ApiResponse.success(
                null,
                "Leave request deleted successfully");
        apiResponse.setRequestId(requestId);
        apiResponse.setPath(httpRequest.getRequestURI());

        return ResponseEntity.ok(apiResponse);
    }

    /**
     * Extract client IP address from HttpServletRequest
     */
    private String getClientIpAddress(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty() && !"unknown".equalsIgnoreCase(xForwardedFor)) {
            return xForwardedFor.split(",")[0].trim();
        }
        String xRealIp = request.getHeader("X-Real-IP");
        if (xRealIp != null && !xRealIp.isEmpty() && !"unknown".equalsIgnoreCase(xRealIp)) {
            return xRealIp;
        }
        return request.getRemoteAddr();
    }
}
