package com.godteam.services.attendanceservice.controller;

import com.godteam.services.attendanceservice.dto.response.ApiResponse;
import com.godteam.services.attendanceservice.dto.response.WorkShiftResponse;
import com.godteam.services.attendanceservice.service.WorkShiftService;
import com.godteam.services.attendanceservice.util.RequestIdGenerator;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller cho WorkShift endpoints
 */
@Slf4j
@RestController
@RequestMapping("/work-shifts")
@RequiredArgsConstructor
public class WorkShiftController {

        private final WorkShiftService workShiftService;

        /**
         * Lấy tất cả work shifts active
         * GET /work-shifts
         */
        @GetMapping
        public ResponseEntity<ApiResponse<List<WorkShiftResponse>>> getAllWorkShifts(
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Getting all active work shifts", requestId);

                List<WorkShiftResponse> response = workShiftService.getAllActiveWorkShifts();
                ApiResponse<List<WorkShiftResponse>> apiResponse = ApiResponse.success(
                                response,
                                "Work shifts retrieved successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Lấy work shift theo ID
         * GET /work-shifts/{id}
         */
        @GetMapping("/{id}")
        public ResponseEntity<ApiResponse<WorkShiftResponse>> getWorkShiftById(
                        @PathVariable("id") Long id,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Getting work shift by id: {}", requestId, id);

                WorkShiftResponse response = workShiftService.getWorkShiftById(id);
                ApiResponse<WorkShiftResponse> apiResponse = ApiResponse.success(
                                response,
                                "Work shift retrieved successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Lấy work shift theo name
         * GET /work-shifts/name/{name}
         */
        @GetMapping("/name/{name}")
        public ResponseEntity<ApiResponse<WorkShiftResponse>> getWorkShiftByName(
                        @PathVariable("name") String name,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Getting work shift by name: {}", requestId, name);

                WorkShiftResponse response = workShiftService.getWorkShiftByName(name);
                ApiResponse<WorkShiftResponse> apiResponse = ApiResponse.success(
                                response,
                                "Work shift retrieved successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }
}
