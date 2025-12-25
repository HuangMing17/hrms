package com.godteam.services.departmentservice.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO cho response thống kê department
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DepartmentStatisticsResponse {

    private Long departmentId;
    private String departmentName;
    private String departmentCode;
    
    // Employee statistics (cần gọi employee-service để lấy)
    private Long totalEmployees;
    private Long activeEmployees;
    private Long inactiveEmployees;
    
    // Position statistics
    private Long totalPositions;
    private Long activePositions;
    
    // Hierarchy statistics
    private Long subDepartmentsCount;
    
    // Manager info
    private Boolean hasManager;
    private Long managerId;
}

