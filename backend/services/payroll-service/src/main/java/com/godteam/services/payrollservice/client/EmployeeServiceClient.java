package com.godteam.services.payrollservice.client;

import com.godteam.services.payrollservice.dto.response.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.Map;

/**
 * Client để gọi Employee Service API
 * Sử dụng để lấy thông tin employee (name, code) để populate vào
 * PayrollResponse và SalaryResponse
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
            String url = employeeServiceUrl + "/employees/internal/" + employeeId;
            log.debug("Calling employee-service internal endpoint to get employee: {} from URL: {}", employeeId, url);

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

                // Kiểm tra xem employee có bị xóa không
                Object deletedObj = employee.get("deleted");
                Object statusObj = employee.get("status");
                
                // Nếu employee đã bị xóa (deleted = true) hoặc status = TERMINATED, trả về null
                if (deletedObj != null && Boolean.TRUE.equals(deletedObj)) {
                    log.debug("Employee {} is deleted, skipping", employeeId);
                    return null;
                }
                
                // Kiểm tra status = TERMINATED (có thể là dấu hiệu employee đã bị xóa)
                if (statusObj != null && "TERMINATED".equals(statusObj.toString())) {
                    log.debug("Employee {} has TERMINATED status, skipping", employeeId);
                    return null;
                }

                String employeeName = getStringValue(employee, "fullName");
                String employeeCode = getStringValue(employee, "employeeCode");

                log.debug("Extracted - employeeName: {}, employeeCode: {}", employeeName, employeeCode);

                if (employeeName != null || employeeCode != null) {
                    Map<String, String> result = new HashMap<>();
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

    private String getStringValue(Map<String, Object> map, String key) {
        Object value = map.get(key);
        return value != null ? value.toString() : null;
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

            ResponseEntity<ApiResponse<Map<String, Object>>> response = directRestTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    null,
                    responseType);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null
                    && response.getBody().getData() != null) {
                Map<String, Object> employee = response.getBody().getData();

                // Debug: log raw values before extraction
                Object positionTitleObj = employee.get("positionTitle");
                Object positionIdObj = employee.get("positionId");
                Object departmentNameObj = employee.get("departmentName");
                Object departmentIdObj = employee.get("departmentId");

                log.debug(
                        "Raw values from response - positionId: {}, positionTitle: {}, departmentId: {}, departmentName: {}",
                        positionIdObj, positionTitleObj, departmentIdObj, departmentNameObj);

                String employeeName = getStringValue(employee, "fullName");
                String employeeCode = getStringValue(employee, "employeeCode");
                String email = getStringValue(employee, "email");
                String departmentName = getStringValue(employee, "departmentName");
                String departmentId = getStringValue(employee, "departmentId");
                String positionTitle = getStringValue(employee, "positionTitle");

                log.debug(
                        "Extracted - employeeName: {}, employeeCode: {}, email: {}, departmentName: {}, departmentId: {}, positionTitle: {}",
                        employeeName, employeeCode, email, departmentName, departmentId, positionTitle);

                // Debug: log all keys in the map to see what's available
                if (positionTitle == null || positionTitle.isEmpty()) {
                    log.warn(
                            "positionTitle is null or empty for employeeId: {}. positionId: {}. Available keys in response: {}",
                            employeeId, positionIdObj, employee.keySet());
                    // Log full employee map for debugging
                    log.debug("Full employee data: {}", employee);
                }

                Map<String, String> result = new HashMap<>();
                result.put("employeeName", employeeName != null ? employeeName : "");
                result.put("employeeCode", employeeCode != null ? employeeCode : "");
                result.put("email", email != null ? email : "");
                result.put("departmentName", departmentName != null ? departmentName : "");
                result.put("departmentId", departmentId != null ? departmentId : "");
                result.put("positionTitle", positionTitle != null ? positionTitle : "");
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
}
