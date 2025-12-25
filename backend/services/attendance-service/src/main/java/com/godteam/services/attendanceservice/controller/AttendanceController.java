package com.godteam.services.attendanceservice.controller;

import com.godteam.services.attendanceservice.dto.request.CheckInRequest;
import com.godteam.services.attendanceservice.dto.request.CheckOutRequest;
import com.godteam.services.attendanceservice.dto.request.CreateManualAttendanceRequest;
import com.godteam.services.attendanceservice.dto.response.ApiResponse;
import com.godteam.services.attendanceservice.dto.response.AttendanceResponse;
import com.godteam.services.attendanceservice.dto.response.AttendanceSummaryResponse;
import com.godteam.services.attendanceservice.service.AttendanceService;
import com.godteam.services.attendanceservice.util.RequestIdGenerator;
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
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;

import java.time.LocalDate;

/**
 * REST Controller cho Attendance endpoints
 * Tất cả responses đều trả về format chuẩn ApiResponse
 */
@Slf4j
@RestController
@RequestMapping("/attendance")
@RequiredArgsConstructor
public class AttendanceController {

        private final AttendanceService attendanceService;

        /**
         * Check-in nhân viên
         * POST /attendance/check-in/{employeeId}
         * Quyền: ADMIN, HR, MANAGER, EMPLOYEE (chỉ check-in của chính mình)
         */
        @PostMapping("/check-in/{employeeId}")
        @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER', 'EMPLOYEE')")
        public ResponseEntity<ApiResponse<AttendanceResponse>> checkIn(
                        @PathVariable("employeeId") Long employeeId,
                        @Valid @RequestBody CheckInRequest request,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Check-in for employee: {}", requestId, employeeId);

                AttendanceResponse response = attendanceService.checkIn(employeeId, request);
                ApiResponse<AttendanceResponse> apiResponse = ApiResponse.success(
                                response,
                                "Check-in successful",
                                HttpStatus.CREATED.value());
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.status(HttpStatus.CREATED).body(apiResponse);
        }

        /**
         * Check-out nhân viên
         * POST /attendance/check-out/{employeeId}
         * Quyền: ADMIN, HR, MANAGER, EMPLOYEE (chỉ check-out của chính mình)
         */
        @PostMapping("/check-out/{employeeId}")
        @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER', 'EMPLOYEE')")
        public ResponseEntity<ApiResponse<AttendanceResponse>> checkOut(
                        @PathVariable("employeeId") Long employeeId,
                        @Valid @RequestBody CheckOutRequest request,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Check-out for employee: {}", requestId, employeeId);

                AttendanceResponse response = attendanceService.checkOut(employeeId, request);
                ApiResponse<AttendanceResponse> apiResponse = ApiResponse.success(
                                response,
                                "Check-out successful");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Tạo bản ghi chấm công thủ công
         * POST /attendance
         * Quyền: ADMIN, HR, MANAGER
         */
        @PostMapping
        @PreAuthorize("hasRole('ADMIN') or hasRole('HR') or hasRole('MANAGER')")
        public ResponseEntity<ApiResponse<AttendanceResponse>> createManualAttendance(
                        @Valid @RequestBody CreateManualAttendanceRequest request,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Creating manual attendance for employee: {}", requestId,
                                request.getEmployeeId());

                AttendanceResponse response = attendanceService.createManualAttendance(request);
                ApiResponse<AttendanceResponse> apiResponse = ApiResponse.success(
                                response,
                                "Manual attendance created successfully",
                                HttpStatus.CREATED.value());
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.status(HttpStatus.CREATED).body(apiResponse);
        }

        /**
         * Lấy thông tin chấm công theo ID
         * GET /attendance/{id}
         * Quyền: ADMIN, HR, MANAGER, EMPLOYEE
         */
        @GetMapping("/{id}")
        @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER', 'EMPLOYEE')")
        public ResponseEntity<ApiResponse<AttendanceResponse>> getAttendanceById(
                        @PathVariable("id") Long id,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Getting attendance by id: {}", requestId, id);

                AttendanceResponse response = attendanceService.getAttendanceById(id);
                ApiResponse<AttendanceResponse> apiResponse = ApiResponse.success(
                                response,
                                "Attendance retrieved successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Lấy chấm công của nhân viên trong ngày
         * GET /attendance/employee/{employeeId}/date/{date}
         * Quyền: ADMIN, HR, MANAGER, EMPLOYEE
         */
        @GetMapping("/employee/{employeeId}/date/{date}")
        @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER', 'EMPLOYEE')")
        public ResponseEntity<ApiResponse<AttendanceResponse>> getTodayAttendance(
                        @PathVariable("employeeId") Long employeeId,
                        @PathVariable("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Getting attendance for employee: {} on date: {}", requestId, employeeId,
                                date);

                AttendanceResponse response = attendanceService.getTodayAttendance(employeeId, date);
                ApiResponse<AttendanceResponse> apiResponse = ApiResponse.success(
                                response,
                                "Attendance retrieved successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Lấy lịch sử chấm công của nhân viên
         * GET /attendance/employee/{employeeId}/history
         * Quyền: ADMIN, HR, MANAGER, EMPLOYEE
         */
        @GetMapping("/employee/{employeeId}/history")
        @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER', 'EMPLOYEE')")
        public ResponseEntity<ApiResponse<Page<AttendanceResponse>>> getEmployeeAttendanceHistory(
                        @PathVariable("employeeId") Long employeeId,
                        @RequestParam("startDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                        @RequestParam("endDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
                        @RequestParam(value = "page", defaultValue = "0") Integer page,
                        @RequestParam(value = "size", defaultValue = "20") Integer size,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Getting attendance history for employee: {}", requestId, employeeId);

                Pageable pageable = PageRequest.of(page, size, Sort.by("attendanceDate").descending());
                Page<AttendanceResponse> response = attendanceService.getEmployeeAttendanceHistory(
                                employeeId, startDate, endDate, pageable);

                ApiResponse<Page<AttendanceResponse>> apiResponse = ApiResponse.success(
                                response,
                                "Attendance history retrieved successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Lấy báo cáo chấm công
         * GET /attendance/report
         * Quyền: ADMIN, HR, MANAGER
         */
        @GetMapping("/report")
        @PreAuthorize("hasRole('ADMIN') or hasRole('HR') or hasRole('MANAGER')")
        public ResponseEntity<ApiResponse<Page<AttendanceResponse>>> getAttendanceReport(
                        @RequestParam(value = "departmentId", required = false) Long departmentId,
                        @RequestParam("startDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
                        @RequestParam("endDate") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
                        @RequestParam(value = "page", defaultValue = "0") Integer page,
                        @RequestParam(value = "size", defaultValue = "20") Integer size,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Getting attendance report", requestId);

                Pageable pageable = PageRequest.of(page, size, Sort.by("attendanceDate").descending());
                Page<AttendanceResponse> response = attendanceService.getAttendanceReport(
                                departmentId, startDate, endDate, pageable);

                ApiResponse<Page<AttendanceResponse>> apiResponse = ApiResponse.success(
                                response,
                                "Attendance report retrieved successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Internal endpoint: Lấy tổng quan chấm công của nhân viên (không cần authentication)
         * GET /attendance/internal/employee/{employeeId}/summary?month={month}&year={year}
         * Dùng cho service-to-service calls (ví dụ: Payroll Service)
         */
        @GetMapping("/internal/employee/{employeeId}/summary")
        public ResponseEntity<ApiResponse<AttendanceSummaryResponse>> getEmployeeAttendanceSummaryInternal(
                        @PathVariable("employeeId") Long employeeId,
                        @RequestParam("month") Integer month,
                        @RequestParam("year") Integer year,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.debug("[RequestId: {}] Internal call - Getting attendance summary for employee: {} - {}/{}",
                                requestId, employeeId, month, year);

                AttendanceSummaryResponse response = attendanceService.getEmployeeAttendanceSummary(employeeId, month,
                                year);
                ApiResponse<AttendanceSummaryResponse> apiResponse = ApiResponse.success(
                                response,
                                "Attendance summary retrieved successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Lấy tổng quan chấm công của nhân viên
         * GET /attendance/employee/{employeeId}/summary
         * Quyền: ADMIN, HR, MANAGER, EMPLOYEE
         */
        @GetMapping("/employee/{employeeId}/summary")
        @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER', 'EMPLOYEE')")
        public ResponseEntity<ApiResponse<AttendanceSummaryResponse>> getEmployeeAttendanceSummary(
                        @PathVariable("employeeId") Long employeeId,
                        @RequestParam("month") Integer month,
                        @RequestParam("year") Integer year,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Getting attendance summary for employee: {} - {}/{}",
                                requestId, employeeId, month, year);

                AttendanceSummaryResponse response = attendanceService.getEmployeeAttendanceSummary(employeeId, month,
                                year);
                ApiResponse<AttendanceSummaryResponse> apiResponse = ApiResponse.success(
                                response,
                                "Attendance summary retrieved successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Cập nhật bản ghi chấm công
         * PUT /attendance/{id}
         * Quyền: ADMIN, HR, MANAGER
         */
        @PutMapping("/{id}")
        @PreAuthorize("hasRole('ADMIN') or hasRole('HR') or hasRole('MANAGER')")
        public ResponseEntity<ApiResponse<AttendanceResponse>> updateAttendance(
                        @PathVariable("id") Long id,
                        @Valid @RequestBody CreateManualAttendanceRequest request,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Updating attendance: {}", requestId, id);

                AttendanceResponse response = attendanceService.updateAttendance(id, request);
                ApiResponse<AttendanceResponse> apiResponse = ApiResponse.success(
                                response,
                                "Attendance updated successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Xóa bản ghi chấm công
         * DELETE /attendance/{id}
         * Quyền: ADMIN, HR
         */
        @DeleteMapping("/{id}")
        @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
        public ResponseEntity<ApiResponse<Object>> deleteAttendance(
                        @PathVariable("id") Long id,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Deleting attendance: {}", requestId, id);

                attendanceService.deleteAttendance(id);
                ApiResponse<Object> apiResponse = ApiResponse.success(
                                null,
                                "Attendance deleted successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }
}
