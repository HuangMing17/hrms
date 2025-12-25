package com.godteam.services.employeeservice.client;

import com.godteam.services.employeeservice.dto.response.ApiResponse;
import com.godteam.services.employeeservice.dto.response.DepartmentResponse;
import com.godteam.services.employeeservice.dto.response.PositionResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

/**
 * Client để gọi Department Service API
 * Sử dụng để lấy thông tin department và position để denormalize vào employee
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Slf4j
@Component
public class DepartmentServiceClient {

    private final RestTemplate directRestTemplate;

    @Value("${department-service.url:http://localhost:8083}")
    private String departmentServiceUrl;

    public DepartmentServiceClient(
            @org.springframework.beans.factory.annotation.Qualifier("directRestTemplate") RestTemplate directRestTemplate) {
        this.directRestTemplate = directRestTemplate;
    }

    /**
     * Lấy thông tin department theo ID
     * 
     * @param departmentId ID của department
     * @return DepartmentResponse hoặc null nếu lỗi
     */
    public DepartmentResponse getDepartmentById(Long departmentId) {
        if (departmentId == null) {
            return null;
        }

        try {
            // Sử dụng internal endpoint không cần authentication
            String url = departmentServiceUrl + "/departments/internal/" + departmentId;

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<Void> entity = new HttpEntity<>(headers);

            log.debug("Calling department-service internal endpoint to get department: {}", departmentId);

            ParameterizedTypeReference<ApiResponse<DepartmentResponse>> responseType = new ParameterizedTypeReference<ApiResponse<DepartmentResponse>>() {
            };

            ResponseEntity<ApiResponse<DepartmentResponse>> response = directRestTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    entity,
                    responseType);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null
                    && response.getBody().getData() != null) {
                DepartmentResponse department = response.getBody().getData();
                log.debug("Department retrieved successfully: id={}, name={}",
                        department.getId(), department.getName());
                return department;
            }

            log.warn("Failed to get department from department-service: {}", response.getStatusCode());
            return null;

        } catch (RestClientException e) {
            log.warn("Error calling department-service to get department {}: {}",
                    departmentId, e.getMessage());
            return null;
        } catch (Exception e) {
            log.warn("Unexpected error calling department-service: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Lấy thông tin position theo ID
     * 
     * @param positionId ID của position
     * @return PositionResponse hoặc null nếu lỗi
     */
    public PositionResponse getPositionById(Long positionId) {
        if (positionId == null) {
            return null;
        }

        try {
            // Sử dụng internal endpoint không cần authentication
            String url = departmentServiceUrl + "/positions/internal/" + positionId;

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<Void> entity = new HttpEntity<>(headers);

            log.debug("Calling department-service internal endpoint to get position: {}", positionId);

            ParameterizedTypeReference<ApiResponse<PositionResponse>> responseType = new ParameterizedTypeReference<ApiResponse<PositionResponse>>() {
            };

            ResponseEntity<ApiResponse<PositionResponse>> response = directRestTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    entity,
                    responseType);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null
                    && response.getBody().getData() != null) {
                PositionResponse position = response.getBody().getData();
                log.debug("Position retrieved successfully: id={}, title={}",
                        position.getId(), position.getTitle());
                return position;
            }

            log.warn("Failed to get position from department-service: {}", response.getStatusCode());
            return null;

        } catch (RestClientException e) {
            log.warn("Error calling department-service to get position {}: {}",
                    positionId, e.getMessage());
            return null;
        } catch (Exception e) {
            log.warn("Unexpected error calling department-service: {}", e.getMessage());
            return null;
        }
    }
}
