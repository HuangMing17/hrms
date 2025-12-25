package com.godteam.services.attendanceservice.controller;

import com.godteam.services.attendanceservice.dto.request.CreateWorkScheduleRequest;
import com.godteam.services.attendanceservice.dto.request.UpdateWorkScheduleRequest;
import com.godteam.services.attendanceservice.dto.response.ApiResponse;
import com.godteam.services.attendanceservice.dto.response.WorkScheduleResponse;
import com.godteam.services.attendanceservice.service.WorkScheduleService;
import com.godteam.services.attendanceservice.util.RequestIdGenerator;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/work-schedules")
@RequiredArgsConstructor
@Slf4j
public class WorkScheduleController {

    private final WorkScheduleService workScheduleService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN') or hasRole('HR') or hasRole('MANAGER')")
    public ResponseEntity<ApiResponse<WorkScheduleResponse>> createSchedule(
            @Valid @RequestBody CreateWorkScheduleRequest request,
            HttpServletRequest httpRequest) {
        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Creating work schedule for employee: {}", requestId, request.getEmployeeId());

        WorkScheduleResponse response = workScheduleService.createSchedule(request);
        ApiResponse<WorkScheduleResponse> apiResponse = ApiResponse.success(response, "Work schedule created successfully",
                HttpStatus.CREATED.value());
        apiResponse.setRequestId(requestId);
        apiResponse.setPath(httpRequest.getRequestURI());
        return ResponseEntity.status(HttpStatus.CREATED).body(apiResponse);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('HR') or hasRole('MANAGER')")
    public ResponseEntity<ApiResponse<WorkScheduleResponse>> updateSchedule(
            @PathVariable Long id,
            @Valid @RequestBody UpdateWorkScheduleRequest request,
            HttpServletRequest httpRequest) {
        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Updating work schedule {}", requestId, id);

        WorkScheduleResponse response = workScheduleService.updateSchedule(id, request);
        ApiResponse<WorkScheduleResponse> apiResponse = ApiResponse.success(response, "Work schedule updated successfully");
        apiResponse.setRequestId(requestId);
        apiResponse.setPath(httpRequest.getRequestURI());
        return ResponseEntity.ok(apiResponse);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
    public ResponseEntity<ApiResponse<Object>> deleteSchedule(
            @PathVariable Long id,
            HttpServletRequest httpRequest) {
        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Deleting work schedule {}", requestId, id);

        workScheduleService.deleteSchedule(id);
        ApiResponse<Object> apiResponse = ApiResponse.success(null, "Work schedule deleted successfully");
        apiResponse.setRequestId(requestId);
        apiResponse.setPath(httpRequest.getRequestURI());
        return ResponseEntity.ok(apiResponse);
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN') or hasRole('HR') or hasRole('MANAGER')")
    public ResponseEntity<ApiResponse<Page<WorkScheduleResponse>>> getSchedules(
            @RequestParam(value = "startDate", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(value = "endDate", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(value = "departmentId", required = false) Long departmentId,
            @RequestParam(value = "employeeId", required = false) Long employeeId,
            @RequestParam(value = "page", defaultValue = "0") Integer page,
            @RequestParam(value = "size", defaultValue = "20") Integer size,
            HttpServletRequest httpRequest) {

        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Getting schedules range {} - {}", requestId, startDate, endDate);

        Page<WorkScheduleResponse> response = workScheduleService.getSchedules(startDate, endDate,
                departmentId, employeeId, page, size);

        ApiResponse<Page<WorkScheduleResponse>> apiResponse = ApiResponse.success(
                response,
                "Work schedules retrieved successfully");
        apiResponse.setRequestId(requestId);
        apiResponse.setPath(httpRequest.getRequestURI());
        return ResponseEntity.ok(apiResponse);
    }

    @GetMapping("/employee/{employeeId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER', 'EMPLOYEE')")
    public ResponseEntity<ApiResponse<List<WorkScheduleResponse>>> getEmployeeSchedules(
            @PathVariable Long employeeId,
            @RequestParam(value = "month", required = false) Integer month,
            @RequestParam(value = "year", required = false) Integer year,
            HttpServletRequest httpRequest) {
        String requestId = RequestIdGenerator.generate();
        log.info("[RequestId: {}] Getting schedules for employee {} - {}/{}", requestId, employeeId, month, year);

        List<WorkScheduleResponse> response = workScheduleService.getEmployeeSchedules(employeeId, month, year);
        ApiResponse<List<WorkScheduleResponse>> apiResponse = ApiResponse.success(
                response,
                "Employee schedules retrieved successfully");
        apiResponse.setRequestId(requestId);
        apiResponse.setPath(httpRequest.getRequestURI());
        return ResponseEntity.ok(apiResponse);
    }
}

