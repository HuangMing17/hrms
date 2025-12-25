package com.godteam.services.leaveservice.client;

import com.godteam.services.leaveservice.dto.employee.UpdateEmployeeStatusRequest;
import com.godteam.services.leaveservice.dto.response.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

/**
 * Client để gọi Employee Service API
 * Sử dụng để lấy thông tin employee (name, code) để populate vào
 * LeaveRequestResponse
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Slf4j
@Component
public class EmployeeServiceClient {

    private final RestTemplate directRestTemplate;

    @Value("${employee-service.url:http://localhost:8082}")
    private String employeeServiceUrl;

    public EmployeeServiceClient(
            @Qualifier("directRestTemplate") RestTemplate directRestTemplate) {
        this.directRestTemplate = directRestTemplate;
    }

    /**
     * Lấy thông tin employee theo ID
     * 
     * @param employeeId ID của employee
     * @return Map chứa employeeName, employeeCode hoặc null nếu lỗi
     */
    public Map<String, String> getEmployeeInfo(Long employeeId) {
        if (employeeId == null) {
            return null;
        }

        try {
            // Sử dụng internal endpoint không cần authentication
            // Direct call đến Employee Service (port 8082) không qua API Gateway
            // URL: /employees/internal/{id} vì controller có @RequestMapping("/employees")
            String url = employeeServiceUrl + "/employees/internal/" + employeeId;

            log.debug("Calling employee-service internal endpoint to get employee: {} from URL: {}", employeeId, url);

            // Employee Service trả về ApiResponse<EmployeeResponse>
            // EmployeeResponse là Map<String, Object> khi deserialize từ JSON
            ParameterizedTypeReference<ApiResponse<Map<String, Object>>> responseType = new ParameterizedTypeReference<ApiResponse<Map<String, Object>>>() {
            };

            ResponseEntity<ApiResponse<Map<String, Object>>> response = directRestTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    null,
                    responseType);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null
                    && response.getBody().getData() != null) {
                Map<String, Object> employee = response.getBody().getData();

                String employeeName = getStringValue(employee, "fullName");
                String employeeCode = getStringValue(employee, "employeeCode");

                log.debug("Extracted - employeeName: {}, employeeCode: {}", employeeName, employeeCode);

                if (employeeName != null || employeeCode != null) {
                    Map<String, String> result = new java.util.HashMap<>();
                    result.put("employeeName", employeeName != null ? employeeName : "");
                    result.put("employeeCode", employeeCode != null ? employeeCode : "");
                    return result;
                } else {
                    log.warn("Both employeeName and employeeCode are null for employeeId: {}", employeeId);
                }
            } else {
                log.warn("Failed to get employee from employee-service. Status: {}, Body: {}",
                        response.getStatusCode(), response.getBody());
            }

            return null;

        } catch (RestClientException e) {
            log.warn("RestClientException calling employee-service to get employee {}: {}",
                    employeeId, e.getMessage());
            return null;
        } catch (Exception e) {
            log.warn("Unexpected error calling employee-service: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Lấy thông tin đầy đủ của employee (bao gồm email)
     *
     * @param employeeId ID của employee
     * @return Map chứa employeeName, employeeCode, email hoặc null nếu lỗi
     */
    public Map<String, String> getEmployeeFullInfo(Long employeeId) {
        if (employeeId == null) {
            return null;
        }

        try {
            String url = employeeServiceUrl + "/employees/internal/" + employeeId;
            log.debug("Calling employee-service internal endpoint to get full employee info: {} from URL: {}",
                    employeeId, url);

            ParameterizedTypeReference<ApiResponse<Map<String, Object>>> responseType = new ParameterizedTypeReference<ApiResponse<Map<String, Object>>>() {
            };

            ResponseEntity<ApiResponse<Map<String, Object>>> response = directRestTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    null,
                    responseType);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null
                    && response.getBody().getData() != null) {
                Map<String, Object> employee = response.getBody().getData();

                String employeeName = getStringValue(employee, "fullName");
                String employeeCode = getStringValue(employee, "employeeCode");
                String email = getStringValue(employee, "email");

                log.debug("Extracted - employeeName: {}, employeeCode: {}, email: {}", employeeName, employeeCode,
                        email);

                Map<String, String> result = new java.util.HashMap<>();
                result.put("employeeName", employeeName != null ? employeeName : "");
                result.put("employeeCode", employeeCode != null ? employeeCode : "");
                result.put("email", email != null ? email : "");
                return result;
            } else {
                log.warn("Failed to get employee from employee-service. Status: {}, Body: {}",
                        response.getStatusCode(), response.getBody());
            }

            return null;

        } catch (RestClientException e) {
            log.warn("RestClientException calling employee-service to get employee {}: {}",
                    employeeId, e.getMessage());
            return null;
        } catch (Exception e) {
            log.warn("Unexpected error calling employee-service: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Cập nhật trạng thái nhân viên thông qua internal endpoint
     */
    public boolean updateEmployeeStatus(Long employeeId, String status, String note) {
        if (employeeId == null || status == null) {
            return false;
        }

        try {
            String url = employeeServiceUrl + "/employees/internal/" + employeeId + "/status";
            log.debug("Calling employee-service to update status. employeeId={}, status={}", employeeId, status);

            UpdateEmployeeStatusRequest requestBody = UpdateEmployeeStatusRequest.builder()
                    .status(status)
                    .note(note)
                    .build();

            ParameterizedTypeReference<ApiResponse<Map<String, Object>>> responseType = new ParameterizedTypeReference<ApiResponse<Map<String, Object>>>() {
            };

            HttpEntity<UpdateEmployeeStatusRequest> entity = new HttpEntity<>(requestBody);

            ResponseEntity<ApiResponse<Map<String, Object>>> response = directRestTemplate.exchange(
                    url,
                    HttpMethod.PATCH,
                    entity,
                    responseType);

            if (response.getStatusCode().is2xxSuccessful()) {
                log.info("Updated employee {} status to {}", employeeId, status);
                return true;
            }

            log.warn("Failed to update employee status. Status: {}, Body: {}",
                    response.getStatusCode(), response.getBody());
            return false;
        } catch (Exception e) {
            log.error("Error updating employee {} status via employee-service: {}", employeeId, e.getMessage());
            return false;
        }
    }

    private String getStringValue(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value == null) {
            return null;
        }
        return value.toString();
    }
}
