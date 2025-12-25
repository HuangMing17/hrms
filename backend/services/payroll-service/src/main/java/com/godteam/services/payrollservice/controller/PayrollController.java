package com.godteam.services.payrollservice.controller;

import com.godteam.services.payrollservice.dto.email.SendBulkEmailRequest;
import com.godteam.services.payrollservice.dto.email.SendEmailRequest;
import com.godteam.services.payrollservice.dto.email.SendEmailResponse;
import com.godteam.services.payrollservice.dto.request.CalculatePayrollRequest;
import com.godteam.services.payrollservice.dto.response.ApiResponse;
import com.godteam.services.payrollservice.dto.response.PayrollPreviewResponse;
import com.godteam.services.payrollservice.dto.response.PayrollResponse;
import com.godteam.services.payrollservice.dto.response.PayrollSummaryResponse;
import com.godteam.services.payrollservice.enums.PayrollStatus;
import com.godteam.services.payrollservice.event.AuditLogEvent;
import com.godteam.services.payrollservice.service.EmailService;
import com.godteam.services.payrollservice.service.PayrollService;
import com.godteam.services.payrollservice.util.JwtUtil;
import com.godteam.services.payrollservice.util.RequestIdGenerator;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/**
 * REST Controller cho Payroll endpoints
 * Tất cả responses đều trả về format chuẩn ApiResponse
 */
@Slf4j
@RestController
@RequestMapping("/payrolls")
@RequiredArgsConstructor
public class PayrollController {

        private final PayrollService payrollService;
        private final EmailService emailService;
        private final com.godteam.services.payrollservice.service.EventPublisherService eventPublisherService;
        private final JwtUtil jwtUtil;

        /**
         * Lương tạm tính (preview) cho tháng/năm
         * GET /payrolls/preview
         */
        @GetMapping("/preview")
        @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER', 'EMPLOYEE')")
        public ResponseEntity<ApiResponse<List<PayrollPreviewResponse>>> previewPayroll(
                        @RequestParam("month") Integer month,
                        @RequestParam("year") Integer year,
                        @RequestParam(value = "departmentId", required = false) Long departmentId,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Preview payroll for period: {}/{}", requestId, month, year);

                List<PayrollPreviewResponse> response = payrollService.previewPayroll(month, year, departmentId);
                ApiResponse<List<PayrollPreviewResponse>> apiResponse = ApiResponse.success(
                                response,
                                "Payroll preview generated successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Tính lương cho nhân viên hoặc phòng ban
         * POST /payrolls/calculate
         */
        @PostMapping("/calculate")
        @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
        public ResponseEntity<ApiResponse<List<PayrollResponse>>> calculatePayroll(
                        @Valid @RequestBody CalculatePayrollRequest request,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Calculating payroll for period: {}/{}",
                                requestId, request.getPayPeriodMonth(), request.getPayPeriodYear());

                List<PayrollResponse> response = payrollService.calculatePayroll(request);
                ApiResponse<List<PayrollResponse>> apiResponse = ApiResponse.success(
                                response,
                                "Payroll calculated successfully",
                                HttpStatus.CREATED.value());
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                // Publish audit log events for all created payrolls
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

                        // Publish audit log for each payroll created
                        for (PayrollResponse payroll : response) {
                                AuditLogEvent auditEvent = AuditLogEvent.builder()
                                                .action("CREATE_PAYROLL")
                                                .entity("Payroll")
                                                .entityId(payroll.getId())
                                                .userId(userId)
                                                .username(username != null ? username : "System")
                                                .details(String.format(
                                                                "Calculated payroll: ID=%d, Employee=%d, Period=%d/%d, NetPay=%.2f",
                                                                payroll.getId(), payroll.getEmployeeId(),
                                                                request.getPayPeriodMonth(), request.getPayPeriodYear(),
                                                                payroll.getNetPay()))
                                                .requestId(requestId)
                                                .ipAddress(ipAddress)
                                                .userAgent(userAgent)
                                                .build();
                                eventPublisherService.publishAuditLog(auditEvent);
                        }
                } catch (Exception e) {
                        log.warn("Failed to publish audit log: {}", e.getMessage());
                }

                return ResponseEntity.status(HttpStatus.CREATED).body(apiResponse);
        }

        /**
         * Lấy thông tin bảng lương theo ID
         * GET /payrolls/{id}
         */
        @GetMapping("/{id}")
        @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER', 'EMPLOYEE')")
        public ResponseEntity<ApiResponse<PayrollResponse>> getPayrollById(
                        @PathVariable("id") Long id,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Getting payroll by id: {}", requestId, id);

                PayrollResponse response = payrollService.getPayrollById(id);
                ApiResponse<PayrollResponse> apiResponse = ApiResponse.success(
                                response,
                                "Payroll retrieved successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Lấy bảng lương của nhân viên theo tháng/năm
         * GET /payrolls/employee/{employeeId}
         */
        @GetMapping("/employee/{employeeId}")
        @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER', 'EMPLOYEE')")
        public ResponseEntity<ApiResponse<PayrollResponse>> getEmployeePayroll(
                        @PathVariable("employeeId") Long employeeId,
                        @RequestParam("month") Integer month,
                        @RequestParam("year") Integer year,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Getting payroll for employee: {} - {}/{}", requestId, employeeId, month,
                                year);

                PayrollResponse response = payrollService.getEmployeePayroll(employeeId, month, year);
                ApiResponse<PayrollResponse> apiResponse = ApiResponse.success(
                                response,
                                "Payroll retrieved successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Lấy lịch sử lương của nhân viên
         * GET /payrolls/employee/{employeeId}/history
         */
        @GetMapping("/employee/{employeeId}/history")
        @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER', 'EMPLOYEE')")
        public ResponseEntity<ApiResponse<Page<PayrollResponse>>> getEmployeePayrollHistory(
                        @PathVariable("employeeId") Long employeeId,
                        @RequestParam(value = "startDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                        @RequestParam(value = "endDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
                        @RequestParam(value = "page", defaultValue = "0") Integer page,
                        @RequestParam(value = "size", defaultValue = "20") Integer size,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Getting payroll history for employee: {}", requestId, employeeId);

                if (startDate == null) {
                        startDate = LocalDate.now().minusMonths(12);
                }
                if (endDate == null) {
                        endDate = LocalDate.now();
                }

                Pageable pageable = PageRequest.of(page, size, Sort.by("payPeriodYear", "payPeriodMonth").descending());
                Page<PayrollResponse> response = payrollService.getEmployeePayrollHistory(employeeId, startDate,
                                endDate, pageable);

                ApiResponse<Page<PayrollResponse>> apiResponse = ApiResponse.success(
                                response,
                                "Payroll history retrieved successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Lấy báo cáo lương theo phòng ban
         * GET /payrolls/department/{departmentId}/report
         */
        @GetMapping("/department/{departmentId}/report")
        @PreAuthorize("hasRole('ADMIN') or hasRole('HR') or hasRole('MANAGER')")
        public ResponseEntity<ApiResponse<Page<PayrollResponse>>> getDepartmentPayrollReport(
                        @PathVariable("departmentId") Long departmentId,
                        @RequestParam("month") Integer month,
                        @RequestParam("year") Integer year,
                        @RequestParam(value = "page", defaultValue = "0") Integer page,
                        @RequestParam(value = "size", defaultValue = "20") Integer size,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Getting payroll report for department: {} - {}/{}",
                                requestId, departmentId, month, year);

                Pageable pageable = PageRequest.of(page, size, Sort.by("netPay").descending());
                Page<PayrollResponse> response = payrollService.getDepartmentPayrollReport(departmentId, month, year,
                                pageable);

                ApiResponse<Page<PayrollResponse>> apiResponse = ApiResponse.success(
                                response,
                                "Department payroll report retrieved successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Lấy tổng quan lương theo tháng/năm
         * GET /payrolls/summary
         */
        @GetMapping("/summary")
        @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
        public ResponseEntity<ApiResponse<PayrollSummaryResponse>> getPayrollSummary(
                        @RequestParam("month") Integer month,
                        @RequestParam("year") Integer year,
                        @RequestParam(value = "departmentId", required = false) Long departmentId,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Getting payroll summary for {}/{}", requestId, month, year);

                PayrollSummaryResponse response = payrollService.getPayrollSummary(month, year, departmentId);
                ApiResponse<PayrollSummaryResponse> apiResponse = ApiResponse.success(
                                response,
                                "Payroll summary retrieved successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Phê duyệt bảng lương
         * POST /payrolls/{id}/approve
         */
        @PostMapping("/{id}/approve")
        @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
        public ResponseEntity<ApiResponse<PayrollResponse>> approvePayroll(
                        @PathVariable("id") Long id,
                        @RequestParam("approverId") Long approverId,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Approving payroll: {} by approver: {}", requestId, id, approverId);

                PayrollResponse response = payrollService.approvePayroll(id, approverId);
                ApiResponse<PayrollResponse> apiResponse = ApiResponse.success(
                                response,
                                "Payroll approved successfully");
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
                                        .action("APPROVE_PAYROLL")
                                        .entity("Payroll")
                                        .entityId(id)
                                        .userId(userId)
                                        .username(username != null ? username : "System")
                                        .details(String.format("Approved payroll: ID=%d, Employee=%d, NetPay=%.2f",
                                                        id, response.getEmployeeId(), response.getNetPay()))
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
         * Hoàn tất thanh toán bảng lương
         * POST /payrolls/{id}/complete
         */
        @PostMapping("/{id}/complete")
        @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
        public ResponseEntity<ApiResponse<PayrollResponse>> completePayroll(
                        @PathVariable("id") Long id,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Completing payroll: {}", requestId, id);

                PayrollResponse response = payrollService.completePayroll(id);
                ApiResponse<PayrollResponse> apiResponse = ApiResponse.success(
                                response,
                                "Payroll completed successfully");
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
                                        .action("COMPLETE_PAYROLL")
                                        .entity("Payroll")
                                        .entityId(id)
                                        .userId(userId)
                                        .username(username != null ? username : "System")
                                        .details(String.format("Completed payroll: ID=%d, Employee=%d, NetPay=%.2f",
                                                        id, response.getEmployeeId(), response.getNetPay()))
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
         * Cập nhật bảng lương
         * PUT /payrolls/{id}
         */
        @PutMapping("/{id}")
        @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
        public ResponseEntity<ApiResponse<PayrollResponse>> updatePayroll(
                        @PathVariable("id") Long id,
                        @Valid @RequestBody CalculatePayrollRequest request,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Updating payroll: {}", requestId, id);

                PayrollResponse response = payrollService.updatePayroll(id, request);
                ApiResponse<PayrollResponse> apiResponse = ApiResponse.success(
                                response,
                                "Payroll updated successfully");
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
                                        .action("UPDATE_PAYROLL")
                                        .entity("Payroll")
                                        .entityId(id)
                                        .userId(userId)
                                        .username(username != null ? username : "System")
                                        .details(String.format("Updated payroll: ID=%d, Employee=%d",
                                                        id, response.getEmployeeId()))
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
         * Xóa bảng lương (soft delete)
         * DELETE /payrolls/{id}
         */
        @DeleteMapping("/{id}")
        @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
        public ResponseEntity<ApiResponse<Object>> deletePayroll(
                        @PathVariable("id") Long id,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Deleting payroll: {}", requestId, id);

                payrollService.deletePayroll(id);
                ApiResponse<Object> apiResponse = ApiResponse.success(
                                null,
                                "Payroll deleted successfully");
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
                                        .action("DELETE_PAYROLL")
                                        .entity("Payroll")
                                        .entityId(id)
                                        .userId(userId)
                                        .username(username != null ? username : "System")
                                        .details(String.format("Deleted payroll: ID=%d", id))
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
         * Gửi email payslip cho 1 payroll
         * POST /payrolls/{id}/send-email
         */
        @PostMapping("/{id}/send-email")
        @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER')")
        public ResponseEntity<ApiResponse<SendEmailResponse>> sendPayslipEmail(
                        @PathVariable("id") Long id,
                        @RequestBody(required = false) SendEmailRequest request,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Sending payslip email for payroll: {}", requestId, id);

                // Create request if not provided
                if (request == null) {
                        request = new SendEmailRequest();
                }
                request.setPayrollId(id);

                // Publish event for async email sending
                try {
                        PayrollResponse payrollResponse = payrollService.getPayrollById(id);
                        if (payrollResponse != null && payrollResponse.getEmployeeId() != null) {
                                com.godteam.services.payrollservice.event.PayslipEmailRequestedEvent event = com.godteam.services.payrollservice.event.PayslipEmailRequestedEvent
                                                .builder()
                                                .payrollId(id)
                                                .employeeId(payrollResponse.getEmployeeId())
                                                .sentBy(request.getSentBy())
                                                .customSubject(request.getCustomSubject())
                                                .customMessage(request.getCustomMessage())
                                                .build();

                                eventPublisherService.publishPayslipEmailRequested(event);

                                SendEmailResponse response = SendEmailResponse.builder()
                                                .totalAttempted(1)
                                                .successCount(1)
                                                .failedCount(0)
                                                .message("Email request queued successfully")
                                                .build();

                                ApiResponse<SendEmailResponse> apiResponse = ApiResponse.success(
                                                response,
                                                "Email request queued successfully");
                                apiResponse.setRequestId(requestId);
                                apiResponse.setPath(httpRequest.getRequestURI());
                                return ResponseEntity.ok(apiResponse);
                        }
                } catch (Exception e) {
                        log.warn("Failed to publish email event, falling back to direct call: {}", e.getMessage());
                }

                // Fallback to direct call
                SendEmailResponse response = emailService.sendPayslipEmail(request);

                ApiResponse<SendEmailResponse> apiResponse = ApiResponse.success(
                                response,
                                response.getMessage());
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Gửi email payslip hàng loạt
         * POST /payrolls/send-bulk-email
         */
        @PostMapping("/send-bulk-email")
        @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER')")
        public ResponseEntity<ApiResponse<SendEmailResponse>> sendBulkPayslipEmails(
                        @Valid @RequestBody SendBulkEmailRequest request,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Sending bulk payslip emails for {} payrolls",
                                requestId, request.getPayrollIds().size());

                SendEmailResponse response = emailService.sendBulkPayslipEmails(request);

                ApiResponse<SendEmailResponse> apiResponse = ApiResponse.success(
                                response,
                                response.getMessage());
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
