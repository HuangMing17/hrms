package com.godteam.services.departmentservice.controller;

import com.godteam.services.departmentservice.dto.request.CreatePositionRequest;
import com.godteam.services.departmentservice.dto.request.UpdatePositionRequest;
import com.godteam.services.departmentservice.dto.response.ApiResponse;
import com.godteam.services.departmentservice.dto.response.PositionResponse;
import com.godteam.services.departmentservice.enums.PositionLevel;
import com.godteam.services.departmentservice.service.PositionService;
import com.godteam.services.departmentservice.util.RequestIdGenerator;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller cho Position endpoints
 * Tất cả responses đều trả về format chuẩn ApiResponse
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Slf4j
@RestController
@RequestMapping("/positions")
@RequiredArgsConstructor
public class PositionController {

        private final PositionService positionService;

        /**
         * Tạo position mới
         * POST /positions
         * Quyền: ADMIN, HR
         */
        @PostMapping
        @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
        public ResponseEntity<ApiResponse<PositionResponse>> createPosition(
                        @Valid @RequestBody CreatePositionRequest request,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Creating new position: {}", requestId, request.getCode());

                PositionResponse response = positionService.createPosition(request);
                ApiResponse<PositionResponse> apiResponse = ApiResponse.success(
                                response,
                                "Position created successfully",
                                HttpStatus.CREATED.value());
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.status(HttpStatus.CREATED).body(apiResponse);
        }

        /**
         * Cập nhật position
         * PUT /positions/{id}
         * Quyền: ADMIN, HR
         */
        @PutMapping("/{id}")
        @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
        public ResponseEntity<ApiResponse<PositionResponse>> updatePosition(
                        @PathVariable("id") Long id,
                        @Valid @RequestBody UpdatePositionRequest request,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Updating position: {}", requestId, id);

                PositionResponse response = positionService.updatePosition(id, request);
                ApiResponse<PositionResponse> apiResponse = ApiResponse.success(
                                response,
                                "Position updated successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Lấy position theo ID
         * GET /positions/{id}
         * Quyền: ADMIN, HR, MANAGER, EMPLOYEE
         */
        @GetMapping("/{id}")
        @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER', 'EMPLOYEE')")
        public ResponseEntity<ApiResponse<PositionResponse>> getPositionById(
                        @PathVariable("id") Long id,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Getting position by id: {}", requestId, id);

                PositionResponse response = positionService.getPositionById(id);
                ApiResponse<PositionResponse> apiResponse = ApiResponse.success(
                                response,
                                "Position retrieved successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Internal endpoint: Lấy position theo ID (không cần authentication)
         * GET /positions/internal/{id}
         * Dùng cho service-to-service calls (ví dụ: Employee Service)
         */
        @GetMapping("/internal/{id}")
        public ResponseEntity<ApiResponse<PositionResponse>> getPositionByIdInternal(
                        @PathVariable("id") Long id,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.debug("[RequestId: {}] Internal call - Getting position by id: {}", requestId, id);

                PositionResponse response = positionService.getPositionById(id);
                ApiResponse<PositionResponse> apiResponse = ApiResponse.success(
                                response,
                                "Position retrieved successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Lấy position theo code
         * GET /positions/code/{code}
         * Quyền: ADMIN, HR, MANAGER, EMPLOYEE
         */
        @GetMapping("/code/{code}")
        @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER', 'EMPLOYEE')")
        public ResponseEntity<ApiResponse<PositionResponse>> getPositionByCode(
                        @PathVariable("code") String code,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Getting position by code: {}", requestId, code);

                PositionResponse response = positionService.getPositionByCode(code);
                ApiResponse<PositionResponse> apiResponse = ApiResponse.success(
                                response,
                                "Position retrieved successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Lấy tất cả positions active
         * GET /positions
         * Quyền: ADMIN, HR, MANAGER, EMPLOYEE
         */
        @GetMapping
        @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER', 'EMPLOYEE')")
        public ResponseEntity<ApiResponse<List<PositionResponse>>> getAllPositions(
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Getting all active positions", requestId);

                List<PositionResponse> response = positionService.getAllActivePositions();
                ApiResponse<List<PositionResponse>> apiResponse = ApiResponse.success(
                                response,
                                "Positions retrieved successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Lấy positions theo department
         * GET /positions/department/{departmentId}
         * Quyền: ADMIN, HR, MANAGER, EMPLOYEE
         */
        @GetMapping("/department/{departmentId}")
        @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER', 'EMPLOYEE')")
        public ResponseEntity<ApiResponse<List<PositionResponse>>> getPositionsByDepartment(
                        @PathVariable("departmentId") Long departmentId,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Getting positions by department: {}", requestId, departmentId);

                List<PositionResponse> response = positionService.getPositionsByDepartment(departmentId);
                ApiResponse<List<PositionResponse>> apiResponse = ApiResponse.success(
                                response,
                                "Positions retrieved successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Lấy positions theo level
         * GET /positions/level/{level}
         * Quyền: ADMIN, HR, MANAGER, EMPLOYEE
         */
        @GetMapping("/level/{level}")
        @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER', 'EMPLOYEE')")
        public ResponseEntity<ApiResponse<List<PositionResponse>>> getPositionsByLevel(
                        @PathVariable("level") PositionLevel level,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Getting positions by level: {}", requestId, level);

                List<PositionResponse> response = positionService.getPositionsByLevel(level);
                ApiResponse<List<PositionResponse>> apiResponse = ApiResponse.success(
                                response,
                                "Positions retrieved successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Xóa position (soft delete)
         * DELETE /positions/{id}
         * Quyền: ADMIN, HR
         */
        @DeleteMapping("/{id}")
        @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
        public ResponseEntity<ApiResponse<Object>> deletePosition(
                        @PathVariable("id") Long id,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Deleting position: {}", requestId, id);

                positionService.deletePosition(id);
                ApiResponse<Object> apiResponse = ApiResponse.success(
                                null,
                                "Position deleted successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Kích hoạt position
         * PATCH /positions/{id}/activate
         * Quyền: ADMIN, HR
         */
        @PatchMapping("/{id}/activate")
        @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
        public ResponseEntity<ApiResponse<PositionResponse>> activatePosition(
                        @PathVariable("id") Long id,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Activating position: {}", requestId, id);

                PositionResponse response = positionService.activatePosition(id);
                ApiResponse<PositionResponse> apiResponse = ApiResponse.success(
                                response,
                                "Position activated successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Vô hiệu hóa position
         * PATCH /positions/{id}/deactivate
         * Quyền: ADMIN, HR
         */
        @PatchMapping("/{id}/deactivate")
        @PreAuthorize("hasRole('ADMIN') or hasRole('HR')")
        public ResponseEntity<ApiResponse<PositionResponse>> deactivatePosition(
                        @PathVariable("id") Long id,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Deactivating position: {}", requestId, id);

                PositionResponse response = positionService.deactivatePosition(id);
                ApiResponse<PositionResponse> apiResponse = ApiResponse.success(
                                response,
                                "Position deactivated successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }

        /**
         * Tìm kiếm positions
         * GET /positions/search
         * Quyền: ADMIN, HR, MANAGER, EMPLOYEE
         */
        @GetMapping("/search")
        @PreAuthorize("hasAnyRole('ADMIN', 'HR', 'MANAGER', 'EMPLOYEE')")
        public ResponseEntity<ApiResponse<List<PositionResponse>>> searchPositions(
                        @RequestParam(value = "keyword", required = false) String keyword,
                        HttpServletRequest httpRequest) {

                String requestId = RequestIdGenerator.generate();
                log.info("[RequestId: {}] Searching positions with keyword: {}", requestId, keyword);

                List<PositionResponse> response = positionService.searchPositions(keyword);
                ApiResponse<List<PositionResponse>> apiResponse = ApiResponse.success(
                                response,
                                "Positions retrieved successfully");
                apiResponse.setRequestId(requestId);
                apiResponse.setPath(httpRequest.getRequestURI());

                return ResponseEntity.ok(apiResponse);
        }
}
