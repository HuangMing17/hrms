package com.godteam.services.employeeservice.client;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.HttpClientErrorException;

import java.util.Map;

/**
 * Client để gọi Audit Service API
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Slf4j
@Component
public class AuditServiceClient {

    private final RestTemplate directRestTemplate;

    @Value("${audit-service.url:http://localhost:8090}")
    private String auditServiceUrl;

    public AuditServiceClient(
            @org.springframework.beans.factory.annotation.Qualifier("directRestTemplate") RestTemplate directRestTemplate) {
        this.directRestTemplate = directRestTemplate;
    }

    /**
     * Tạo audit log trong audit-service
     * 
     * @param action Hành động (VD: CREATE_EMPLOYEE, UPDATE_EMPLOYEE)
     * @param entity Loại entity (VD: Employee)
     * @param entityId ID của entity
     * @param userId ID của user thực hiện hành động
     * @param username Tên user
     * @param details Chi tiết bổ sung
     * @param requestId Request ID từ HTTP request
     * @param ipAddress IP address
     * @param userAgent User agent
     */
    public void createAuditLog(
            String action,
            String entity,
            Long entityId,
            Long userId,
            String username,
            String details,
            String requestId,
            String ipAddress,
            String userAgent) {
        try {
            String url = auditServiceUrl + "/audit-logs";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            Map<String, Object> requestBody = Map.of(
                    "action", action,
                    "entity", entity != null ? entity : "Employee",
                    "entityId", entityId != null ? entityId : 0L,
                    "userId", userId != null ? userId : 0L,
                    "username", username != null ? username : "System",
                    "details", details != null ? details : "",
                    "requestId", requestId != null ? requestId : "",
                    "ipAddress", ipAddress != null ? ipAddress : "",
                    "userAgent", userAgent != null ? userAgent : ""
            );

            HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(requestBody, headers);

            log.debug("Calling audit-service to create audit log: action={}, entity={}, entityId={}", 
                    action, requestBody.get("entity"), entityId);

            ParameterizedTypeReference<Map<String, Object>> responseType = 
                    new ParameterizedTypeReference<Map<String, Object>>() {};

            ResponseEntity<Map<String, Object>> response = directRestTemplate.exchange(
                    url,
                    HttpMethod.POST,
                    requestEntity,
                    responseType);

            if (response.getStatusCode().is2xxSuccessful()) {
                log.debug("Audit log created successfully");
            } else {
                log.warn("Failed to create audit log: {}", response.getStatusCode());
            }

        } catch (HttpClientErrorException e) {
            // Log warning nhưng không throw exception để không ảnh hưởng đến flow chính
            log.warn("Error calling audit-service to create audit log: {} - {}", 
                    e.getStatusCode(), e.getMessage());
        } catch (RestClientException e) {
            // Log warning nhưng không throw exception để không ảnh hưởng đến flow chính
            log.warn("Cannot connect to audit-service: {}. Audit log will not be created.", e.getMessage());
        } catch (Exception e) {
            // Log warning nhưng không throw exception để không ảnh hưởng đến flow chính
            log.warn("Unexpected error creating audit log: {}", e.getMessage());
        }
    }
}

