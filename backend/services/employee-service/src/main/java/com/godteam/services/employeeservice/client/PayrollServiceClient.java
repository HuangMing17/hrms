package com.godteam.services.employeeservice.client;

import com.godteam.services.employeeservice.dto.response.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/**
 * Client để gọi Payroll Service API
 * Sử dụng để tự động tạo salary khi tạo employee
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Slf4j
@Component
public class PayrollServiceClient {

    private final RestTemplate directRestTemplate;

    @Value("${payroll-service.url:http://localhost:8086}")
    private String payrollServiceUrl;

    public PayrollServiceClient(
            @org.springframework.beans.factory.annotation.Qualifier("directRestTemplate") RestTemplate directRestTemplate) {
        this.directRestTemplate = directRestTemplate;
    }

    /**
     * Tự động tạo salary cho employee từ baseSalary
     * 
     * @param employeeId ID của employee
     * @param baseSalary Base salary từ position
     * @return true nếu tạo thành công, false nếu lỗi
     */
    public boolean autoCreateSalary(Long employeeId, BigDecimal baseSalary) {
        if (employeeId == null || baseSalary == null) {
            log.warn("Cannot create salary: employeeId or baseSalary is null");
            return false;
        }

        try {
            // Sử dụng internal endpoint không cần authentication
            String url = payrollServiceUrl + "/salaries/internal/auto-create";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            // Tạo request body theo format của internal endpoint
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("employeeId", employeeId);
            requestBody.put("baseSalary", baseSalary);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            log.debug(
                    "Calling payroll-service internal endpoint to auto-create salary for employee: {} with baseSalary: {}",
                    employeeId, baseSalary);

            ParameterizedTypeReference<ApiResponse<Map<String, Object>>> responseType = new ParameterizedTypeReference<ApiResponse<Map<String, Object>>>() {
            };

            ResponseEntity<ApiResponse<Map<String, Object>>> response = directRestTemplate.exchange(
                    url,
                    HttpMethod.POST,
                    entity,
                    responseType);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null
                    && response.getBody().getData() != null) {
                log.info("Salary auto-created successfully for employee: {} with baseSalary: {}",
                        employeeId, baseSalary);
                return true;
            }

            log.warn("Failed to create salary from payroll-service: {}", response.getStatusCode());
            return false;

        } catch (RestClientException e) {
            log.warn("Error calling payroll-service to create salary for employee {}: {}",
                    employeeId, e.getMessage());
            return false;
        } catch (Exception e) {
            log.warn("Unexpected error calling payroll-service: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Cập nhật salary khi thăng chức nhân viên
     * So sánh baseSalary cũ vs mới, chỉ tạo salary mới nếu khác
     * 
     * @param employeeId    ID của employee
     * @param newBaseSalary Base salary mới từ position mới
     * @param effectiveDate Ngày có hiệu lực của salary mới (thường là ngày đầu
     *                      tháng sau)
     * @return true nếu cập nhật thành công, false nếu lỗi hoặc baseSalary không
     *         thay đổi
     */
    public boolean updateSalaryOnPromotion(Long employeeId, BigDecimal newBaseSalary,
            java.time.LocalDate effectiveDate) {
        if (employeeId == null || newBaseSalary == null || effectiveDate == null) {
            log.warn("Cannot update salary on promotion: employeeId, newBaseSalary or effectiveDate is null");
            return false;
        }

        try {
            // Sử dụng internal endpoint không cần authentication
            String url = payrollServiceUrl + "/salaries/internal/promotion-update";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            // Tạo request body
            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("employeeId", employeeId);
            requestBody.put("newBaseSalary", newBaseSalary);
            requestBody.put("effectiveDate", effectiveDate.toString());

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            log.debug(
                    "Calling payroll-service internal endpoint to update salary on promotion for employee: {} with newBaseSalary: {} and effectiveDate: {}",
                    employeeId, newBaseSalary, effectiveDate);

            ParameterizedTypeReference<ApiResponse<Map<String, Object>>> responseType = new ParameterizedTypeReference<ApiResponse<Map<String, Object>>>() {
            };

            ResponseEntity<ApiResponse<Map<String, Object>>> response = directRestTemplate.exchange(
                    url,
                    HttpMethod.POST,
                    entity,
                    responseType);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                // Kiểm tra xem có tạo salary mới không (baseSalary có thay đổi)
                Map<String, Object> data = response.getBody().getData();
                if (data != null) {
                    log.info("Salary updated successfully on promotion for employee: {} with newBaseSalary: {}",
                            employeeId, newBaseSalary);
                    return true;
                } else {
                    // BaseSalary không thay đổi, không tạo salary mới
                    log.debug("BaseSalary unchanged for employee: {}, no new salary created", employeeId);
                    return false;
                }
            }

            log.warn("Failed to update salary on promotion from payroll-service: {}", response.getStatusCode());
            return false;

        } catch (RestClientException e) {
            log.warn("Error calling payroll-service to update salary on promotion for employee {}: {}",
                    employeeId, e.getMessage());
            return false;
        } catch (Exception e) {
            log.warn("Unexpected error calling payroll-service: {}", e.getMessage());
            return false;
        }
    }
}
