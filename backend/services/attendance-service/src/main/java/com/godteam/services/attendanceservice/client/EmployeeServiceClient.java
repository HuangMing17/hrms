package com.godteam.services.attendanceservice.client;

import com.godteam.services.attendanceservice.dto.response.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

/**
 * Client để gọi Employee Service API
 * Sử dụng để lấy thông tin employee (name, code) để populate vào
 * AttendanceResponse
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
     * @return Map chứa employeeName và employeeCode, hoặc null nếu lỗi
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

            log.info("Calling employee-service internal endpoint to get employee: {} from URL: {}", employeeId, url);

            // Employee Service trả về ApiResponse<EmployeeResponse>
            // EmployeeResponse là Map<String, Object> khi deserialize từ JSON
            ParameterizedTypeReference<ApiResponse<Map<String, Object>>> responseType = new ParameterizedTypeReference<ApiResponse<Map<String, Object>>>() {
            };

            ResponseEntity<ApiResponse<Map<String, Object>>> response = directRestTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    null,
                    responseType);

            log.info("Employee service response status: {}", response.getStatusCode());

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null
                    && response.getBody().getData() != null) {
                Map<String, Object> employee = response.getBody().getData();

                log.info("Employee data keys: {}", employee.keySet());

                String employeeName = getStringValue(employee, "fullName");
                String employeeCode = getStringValue(employee, "employeeCode");
                String workShiftId = getStringValue(employee, "workShiftId");
                String departmentId = getStringValue(employee, "departmentId");
                String departmentName = getStringValue(employee, "departmentName");
                String positionTitle = getStringValue(employee, "positionTitle"); // THÊM DÒNG NÀY

                log.info("Extracted - employeeName: {}, employeeCode: {}, workShiftId: {}, positionTitle: {}",
                        employeeName, employeeCode, workShiftId, positionTitle);

                if (employeeName != null || employeeCode != null || workShiftId != null) {
                    Map<String, String> result = new java.util.HashMap<>();
                    result.put("employeeName", employeeName != null ? employeeName : "");
                    result.put("employeeCode", employeeCode != null ? employeeCode : "");
                    putIfNotNull(result, "workShiftId", workShiftId);
                    putIfNotNull(result, "departmentId", departmentId);
                    putIfNotNull(result, "departmentName", departmentName);
                    putIfNotNull(result, "positionTitle", positionTitle); // THÊM DÒNG NÀY
                    return result;
                } else {
                    log.warn("All employee fields are null for employeeId: {}", employeeId);
                }
            } else {
                log.warn("Failed to get employee from employee-service. Status: {}, Body: {}",
                        response.getStatusCode(), response.getBody());
            }

            return null;

        } catch (RestClientException e) {
            log.error("RestClientException calling employee-service to get employee {}: {}",
                    employeeId, e.getMessage(), e);
            return null;
        } catch (Exception e) {
            log.error("Unexpected error calling employee-service: {}", e.getMessage(), e);
            return null;
        }
    }

    private String getStringValue(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value == null) {
            return null;
        }
        return value.toString();
    }

    private void putIfNotNull(Map<String, String> target, String key, String value) {
        if (value != null) {
            target.put(key, value);
        }
    }
}
