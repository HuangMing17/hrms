package com.godteam.services.payrollservice.service;

import com.godteam.services.payrollservice.dto.request.CreateEmployeeAllowanceRequest;
import com.godteam.services.payrollservice.dto.request.UpdateEmployeeAllowanceRequest;
import com.godteam.services.payrollservice.dto.response.EmployeeAllowanceResponse;

import java.util.List;

/**
 * Service interface cho Employee Allowance Management
 */
public interface EmployeeAllowanceService {
    
    /**
     * Gán phụ cấp cho nhân viên
     */
    EmployeeAllowanceResponse createEmployeeAllowance(CreateEmployeeAllowanceRequest request);
    
    /**
     * Lấy tất cả phụ cấp của một nhân viên
     */
    List<EmployeeAllowanceResponse> getEmployeeAllowances(Long employeeId);
    
    /**
     * Lấy phụ cấp theo ID
     */
    EmployeeAllowanceResponse getEmployeeAllowanceById(Long id);
    
    /**
     * Cập nhật phụ cấp của nhân viên
     */
    EmployeeAllowanceResponse updateEmployeeAllowance(Long id, UpdateEmployeeAllowanceRequest request);
    
    /**
     * Xóa phụ cấp của nhân viên (soft delete)
     */
    void deleteEmployeeAllowance(Long id);
}


