package com.godteam.services.notificationservice.client;

import com.godteam.services.notificationservice.dto.response.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import com.godteam.services.notificationservice.exception.LeaveRequestConflictException;

/**
 * Client to call Leave Service API
 */
@Slf4j
@Component
public class LeaveServiceClient {

    private final RestTemplate restTemplate;

    @Value("${leave-service.url:http://localhost:8085}")
    private String leaveServiceUrl;

    public LeaveServiceClient(@Qualifier("directRestTemplate") RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    /**
     * Create leave request via Leave Service API
     * Uses internal endpoint that doesn't require authentication
     */
    public Long createLeaveRequest(Long employeeId, Long leaveTypeId,
            LocalDate startDate, LocalDate endDate,
            String reason) {
        try {
            // Use internal endpoint that doesn't require authentication
            String url = leaveServiceUrl + "/leave-requests/internal/employee/" + employeeId;

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("leaveTypeId", leaveTypeId);
            requestBody.put("startDate", startDate.toString());
            requestBody.put("endDate", endDate.toString());
            requestBody.put("reason", reason != null ? reason : "");

            log.debug("Calling leave-service to create leave request: {}", url);
            log.debug("Request body: {}", requestBody);

            ParameterizedTypeReference<ApiResponse<Map<String, Object>>> responseType = new ParameterizedTypeReference<ApiResponse<Map<String, Object>>>() {
            };

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody);

            ResponseEntity<ApiResponse<Map<String, Object>>> response = restTemplate.exchange(
                    url,
                    HttpMethod.POST,
                    request,
                    responseType);

            if (response.getStatusCode().is2xxSuccessful() &&
                    response.getBody() != null &&
                    response.getBody().getData() != null) {

                Map<String, Object> leaveRequest = response.getBody().getData();
                Object id = leaveRequest.get("id");

                if (id != null) {
                    Long leaveRequestId = id instanceof Long ? (Long) id : Long.parseLong(id.toString());
                    log.info("Leave request created successfully: {}", leaveRequestId);
                    return leaveRequestId;
                }
            }

            log.warn("Failed to create leave request. Status: {}, Body: {}",
                    response.getStatusCode(), response.getBody());
            return null;

        } catch (HttpClientErrorException e) {
            String responseBody = e.getResponseBodyAsString();
            if (e.getStatusCode() == HttpStatus.BAD_REQUEST &&
                    responseBody != null &&
                    responseBody.contains("Conflicting leave request exists")) {
                log.warn("Conflict detected when creating leave request for employee {}: {}", employeeId,
                        responseBody);
                throw new LeaveRequestConflictException(
                        "Đơn nghỉ phép bị trùng với một đơn khác trong cùng khoảng thời gian.");
            }
            log.error("HTTP error calling leave-service: status={}, body={}", e.getStatusCode(), responseBody, e);
            return null;
        } catch (RestClientException e) {
            log.error("RestClientException calling leave-service: {}", e.getMessage(), e);
            return null;
        } catch (Exception e) {
            log.error("Unexpected error calling leave-service: {}", e.getMessage(), e);
            return null;
        }
    }

    /**
     * Get leave types to find matching leave type ID
     */
    public Long findLeaveTypeIdByName(String leaveTypeName) {
        // Default to Annual Leave (ID = 1) if not found
        // This can be enhanced to call Leave Service API to get all leave types
        if (leaveTypeName == null || leaveTypeName.isEmpty()) {
            return 1L; // Default: Annual Leave
        }

        // Simple mapping (can be enhanced)
        String lowerName = leaveTypeName.toLowerCase();
        if (lowerName.contains("annual") || lowerName.contains("phép năm")) {
            return 1L;
        } else if (lowerName.contains("sick") || lowerName.contains("ốm")) {
            return 2L; // Assuming Sick Leave ID = 2
        } else if (lowerName.contains("personal") || lowerName.contains("cá nhân")) {
            return 3L; // Assuming Personal Leave ID = 3
        }

        return 1L; // Default: Annual Leave
    }
}
