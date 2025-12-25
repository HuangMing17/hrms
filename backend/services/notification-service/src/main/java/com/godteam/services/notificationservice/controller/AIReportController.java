package com.godteam.services.notificationservice.controller;

import com.godteam.services.notificationservice.dto.request.AIReportRequest;
import com.godteam.services.notificationservice.dto.response.ApiResponse;
import com.godteam.services.notificationservice.service.AIReportService;
import com.godteam.services.notificationservice.util.RequestIdGenerator;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/ai-reports")
@RequiredArgsConstructor
public class AIReportController {

    private final AIReportService aiReportService;

    @PostMapping("/generate")
    public ResponseEntity<ApiResponse<String>> generateReport(
            @Valid @RequestBody AIReportRequest request,
            HttpServletRequest httpRequest) {

        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Generating overview AI report for filters: {}", requestId, request.getFilters());

        String reportText = aiReportService.generateReport(request);

        ApiResponse<String> api = ApiResponse.success(reportText, "AI report generated successfully",
                HttpStatus.OK.value());
        api.setRequestId(requestId);
        api.setPath(httpRequest.getRequestURI());

        return ResponseEntity.ok(api);
    }

    @PostMapping("/generate/attendance")
    public ResponseEntity<ApiResponse<String>> generateAttendanceReport(
            @Valid @RequestBody AIReportRequest request,
            HttpServletRequest httpRequest) {

        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Generating attendance AI report for filters: {}", requestId, request.getFilters());

        String reportText = aiReportService.generateAttendanceReport(request);

        ApiResponse<String> api = ApiResponse.success(reportText, "Attendance report generated successfully",
                HttpStatus.OK.value());
        api.setRequestId(requestId);
        api.setPath(httpRequest.getRequestURI());

        return ResponseEntity.ok(api);
    }

    @PostMapping("/generate/payroll")
    public ResponseEntity<ApiResponse<String>> generatePayrollReport(
            @Valid @RequestBody AIReportRequest request,
            HttpServletRequest httpRequest) {

        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Generating payroll AI report for filters: {}", requestId, request.getFilters());

        String reportText = aiReportService.generatePayrollReport(request);

        ApiResponse<String> api = ApiResponse.success(reportText, "Payroll report generated successfully",
                HttpStatus.OK.value());
        api.setRequestId(requestId);
        api.setPath(httpRequest.getRequestURI());

        return ResponseEntity.ok(api);
    }

    @PostMapping("/generate/leave")
    public ResponseEntity<ApiResponse<String>> generateLeaveReport(
            @Valid @RequestBody AIReportRequest request,
            HttpServletRequest httpRequest) {

        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Generating leave AI report for filters: {}", requestId, request.getFilters());

        String reportText = aiReportService.generateLeaveReport(request);

        ApiResponse<String> api = ApiResponse.success(reportText, "Leave report generated successfully",
                HttpStatus.OK.value());
        api.setRequestId(requestId);
        api.setPath(httpRequest.getRequestURI());

        return ResponseEntity.ok(api);
    }

    @PostMapping("/generate/schedule")
    public ResponseEntity<ApiResponse<String>> generateScheduleReport(
            @Valid @RequestBody AIReportRequest request,
            HttpServletRequest httpRequest) {

        String requestId = RequestIdGenerator.generate();
        log.warn("[RequestId: {}] Schedule report feature is disabled", requestId);

        ApiResponse<String> api = ApiResponse.error("Schedule report feature has been disabled", HttpStatus.NOT_IMPLEMENTED.value());
        api.setRequestId(requestId);
        api.setPath(httpRequest.getRequestURI());

        return ResponseEntity.status(HttpStatus.NOT_IMPLEMENTED).body(api);
    }

    public static class SendEmailPayload {
        public String reportText;
        public String recipientEmail;
        public AIReportRequest.Filters filters;
    }

    @PostMapping("/send-email")
    public ResponseEntity<ApiResponse<Object>> sendReportEmail(
            @Valid @RequestBody SendEmailPayload payload,
            HttpServletRequest httpRequest) {

        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Sending AI report email to: {}", requestId, payload.recipientEmail);

        aiReportService.sendReportEmail(payload.recipientEmail, payload.reportText, payload.filters);

        ApiResponse<Object> api = ApiResponse.success(null, "AI report email sent successfully");
        api.setRequestId(requestId);
        api.setPath(httpRequest.getRequestURI());

        return ResponseEntity.ok(api);
    }

    /**
     * Export AI report (HTML) ra file DOCX để tải về.
     * Body: { reportText: string, filters: Filters }
     */
    @PostMapping("/export-docx")
    public ResponseEntity<byte[]> exportReportDocx(
            @Valid @RequestBody SendEmailPayload payload,
            HttpServletRequest httpRequest) {

        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Exporting AI report to DOCX", requestId);

        byte[] docxBytes = aiReportService.exportReportToDocx(payload.reportText);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        headers.setContentDispositionFormData("attachment", "bao-cao-ai.docx");
        headers.set("X-Request-Id", requestId);
        headers.set("X-Path", httpRequest.getRequestURI());

        return ResponseEntity.ok()
                .headers(headers)
                .body(docxBytes);
    }
}
