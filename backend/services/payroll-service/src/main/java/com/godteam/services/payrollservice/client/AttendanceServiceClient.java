package com.godteam.services.payrollservice.client;

import com.fasterxml.jackson.databind.ObjectMapper;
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

import java.time.LocalDate;
import java.util.Map;

/**
 * Client để gọi Attendance Service phục vụ tính lương.
 */
@Slf4j
@Component
public class AttendanceServiceClient {

    private final RestTemplate directRestTemplate;
    private final ObjectMapper objectMapper;

    @Value("${attendance-service.url:http://localhost:8084}")
    private String attendanceServiceUrl;

    public AttendanceServiceClient(@Qualifier("directRestTemplate") RestTemplate directRestTemplate) {
        this.directRestTemplate = directRestTemplate;
        this.objectMapper = new ObjectMapper();
    }

    /**
     * Lấy tổng quan chấm công của 1 nhân viên trong 1 tháng/năm.
     * Gọi internal endpoint: GET /attendance/internal/employee/{employeeId}/summary?month=&year=
     * (Internal endpoint không yêu cầu authentication)
     *
     * Trả về Map để tránh phải copy DTO từ service kia.
     */
    public Map<String, Object> getEmployeeAttendanceSummary(Long employeeId, int month, int year) {
        if (employeeId == null) {
            return null;
        }

        try {
            String url = String.format("%s/attendance/internal/employee/%d/summary?month=%d&year=%d",
                    attendanceServiceUrl, employeeId, month, year);
            log.debug("Calling attendance-service internal endpoint for employee {} period {}/{}: {}",
                    employeeId, month, year, url);

            // Use Object as response type since we'll convert it to Map
            ParameterizedTypeReference<ApiResponse<Object>> responseType =
                    new ParameterizedTypeReference<ApiResponse<Object>>() {
                    };

            ResponseEntity<ApiResponse<Object>> response = directRestTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    null,
                    responseType);

            if (response.getStatusCode().is2xxSuccessful()
                    && response.getBody() != null
                    && response.getBody().getData() != null) {
                // Convert response data (AttendanceSummaryResponse) to Map
                Object dataObj = response.getBody().getData();
                Map<String, Object> data = objectMapper.convertValue(dataObj, 
                        objectMapper.getTypeFactory().constructMapType(Map.class, String.class, Object.class));
                log.debug("✅ Successfully retrieved attendance summary for employee {}: {}", employeeId, data);
                return data;
            }

            log.warn("⚠️  Failed to get attendance summary. Status: {}, Body: {}",
                    response.getStatusCode(), response.getBody());
            return null;

        } catch (RestClientException ex) {
            log.warn("RestClientException when calling attendance-service for employee {} period {}/{}: {}",
                    employeeId, month, year, ex.getMessage());
            return null;
        } catch (Exception ex) {
            log.warn("Unexpected error when calling attendance-service: {}", ex.getMessage());
            return null;
        }
    }
}



