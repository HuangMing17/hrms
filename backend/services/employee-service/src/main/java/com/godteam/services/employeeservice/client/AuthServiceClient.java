package com.godteam.services.employeeservice.client;

import com.godteam.services.employeeservice.dto.request.CreateUserRequest;
import com.godteam.services.employeeservice.dto.response.ApiResponse;
import com.godteam.services.employeeservice.dto.response.CreateUserResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.HttpClientErrorException;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Client để gọi Auth Service API
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Slf4j
@Component
public class AuthServiceClient {

    private final RestTemplate directRestTemplate;

    @Value("${auth-service.url:http://localhost:8081}")
    private String authServiceUrl;

    public AuthServiceClient(
            @org.springframework.beans.factory.annotation.Qualifier("directRestTemplate") RestTemplate directRestTemplate) {
        this.directRestTemplate = directRestTemplate;
    }

    /**
     * Tạo user mới trong auth-service
     * 
     * @param request Thông tin user cần tạo
     * @return CreateUserResponse với userId và reset link, null nếu lỗi
     */
    public CreateUserResponse createUser(CreateUserRequest request) {
        try {
            String url = authServiceUrl + "/auth/internal/create-user";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<CreateUserRequest> entity = new HttpEntity<>(request, headers);

            log.info("Calling auth-service to create user: {}", request.getEmail());

            // Sử dụng ParameterizedTypeReference để parse ApiResponse<CreateUserResponse>
            ParameterizedTypeReference<ApiResponse<CreateUserResponse>> responseType = new ParameterizedTypeReference<ApiResponse<CreateUserResponse>>() {
            };

            ResponseEntity<ApiResponse<CreateUserResponse>> response = directRestTemplate.exchange(
                    url,
                    HttpMethod.POST,
                    entity,
                    responseType);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null
                    && response.getBody().getData() != null) {
                CreateUserResponse userResponse = response.getBody().getData();
                log.info("User created successfully in auth-service: userId={}, email={}, resetLink={}",
                        userResponse.getUserId(), request.getEmail(), userResponse.getPasswordResetLink());
                return userResponse;
            }

            // Parse error message từ response body
            String errorMessage = "Failed to create user account";
            if (response.getBody() != null) {
                ApiResponse<CreateUserResponse> errorResponse = response.getBody();
                if (errorResponse.getMessage() != null) {
                    errorMessage = errorResponse.getMessage();
                } else if (errorResponse.getError() != null && errorResponse.getError().getMessage() != null) {
                    errorMessage = errorResponse.getError().getMessage();
                }
            }
            
            log.warn("Failed to create user in auth-service: {} - {}", response.getStatusCode(), errorMessage);
            throw new RuntimeException(errorMessage);

        } catch (HttpClientErrorException e) {
            // Parse error từ HTTP 4xx response
            String errorMessage = "Failed to create user account";
            try {
                if (e.getResponseBodyAsString() != null) {
                    ObjectMapper mapper = new ObjectMapper();
                    ApiResponse<?> errorResponse = mapper.readValue(e.getResponseBodyAsString(), ApiResponse.class);
                    if (errorResponse.getMessage() != null) {
                        errorMessage = errorResponse.getMessage();
                    } else if (errorResponse.getError() != null && errorResponse.getError().getMessage() != null) {
                        errorMessage = errorResponse.getError().getMessage();
                    }
                }
            } catch (Exception parseEx) {
                log.warn("Could not parse error response: {}", parseEx.getMessage());
                errorMessage = e.getMessage();
            }
            
            log.error("Error calling auth-service to create user: {} - {}", e.getStatusCode(), errorMessage);
            throw new RuntimeException(errorMessage, e);
            
        } catch (RestClientException e) {
            log.error("Error calling auth-service to create user: {}", e.getMessage(), e);
            throw new RuntimeException("Cannot connect to auth-service. Please ensure auth-service is running.", e);
        }
    }
}
