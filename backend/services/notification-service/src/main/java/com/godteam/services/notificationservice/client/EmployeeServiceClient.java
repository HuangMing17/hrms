package com.godteam.services.notificationservice.client;

import com.godteam.services.notificationservice.dto.response.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.HashMap;
import java.util.Map;

/**
 * Client để gọi Employee Service API
 * Sử dụng để lấy thông tin employee (name, email) để gửi email
 */
@Slf4j
@Component
public class EmployeeServiceClient {

    private final RestTemplate restTemplate;

    @Value("${employee-service.url:http://localhost:8082}")
    private String employeeServiceUrl;

    public EmployeeServiceClient(@Qualifier("directRestTemplate") RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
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
            // Sử dụng internal endpoint không cần authentication
            String url = employeeServiceUrl + "/employees/internal/" + employeeId;
            log.debug("Calling employee-service internal endpoint to get full employee info: {} from URL: {}",
                    employeeId, url);

            ParameterizedTypeReference<ApiResponse<Map<String, Object>>> responseType = new ParameterizedTypeReference<ApiResponse<Map<String, Object>>>() {
            };

            ResponseEntity<ApiResponse<Map<String, Object>>> response = restTemplate.exchange(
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

                Map<String, String> result = new HashMap<>();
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
     * Find employee ID by email address
     * Uses internal endpoint that doesn't require authentication
     *
     * @param email Email address to search for
     * @return Employee ID or null if not found
     */
    public Long findEmployeeByEmail(String email) {
        if (email == null || email.isEmpty()) {
            return null;
        }

        try {
            // Use internal endpoint that doesn't require authentication
            // Use UriComponentsBuilder to avoid double encoding
            String searchUrl = UriComponentsBuilder.fromHttpUrl(employeeServiceUrl)
                    .path("/employees/internal/search-by-email")
                    .queryParam("email", email)
                    .toUriString();

            log.debug("Searching for employee by email: {} (URL: {})", email, searchUrl);

            ParameterizedTypeReference<ApiResponse<Long>> responseType = new ParameterizedTypeReference<ApiResponse<Long>>() {
            };

            ResponseEntity<ApiResponse<Long>> response = restTemplate.exchange(
                    searchUrl,
                    HttpMethod.GET,
                    null,
                    responseType);

            if (response.getStatusCode().is2xxSuccessful() &&
                    response.getBody() != null &&
                    response.getBody().getData() != null) {

                Long employeeId = response.getBody().getData();
                log.info("Found employee by email: {} -> employeeId: {}", email, employeeId);
                return employeeId;
            }

            log.warn("Employee not found for email: {}", email);
            return null;

        } catch (RestClientException e) {
            log.warn("RestClientException searching employee by email {}: {}", email, e.getMessage());
            return null;
        } catch (Exception e) {
            log.error("Unexpected error searching employee by email {}: {}", email, e.getMessage(), e);
            return null;
        }
    }

    /**
     * Get employee service URL (for use in other services)
     */
    public String getEmployeeServiceUrl() {
        return employeeServiceUrl;
    }

    private String getStringValue(Map<String, Object> map, String key) {
        Object value = map.get(key);
        return value != null ? value.toString() : null;
    }
}
