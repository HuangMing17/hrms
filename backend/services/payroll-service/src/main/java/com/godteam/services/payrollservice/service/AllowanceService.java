package com.godteam.services.payrollservice.service;

import com.godteam.services.payrollservice.dto.request.CreateAllowanceRequest;
import com.godteam.services.payrollservice.dto.response.AllowanceResponse;

import java.util.List;

/**
 * Service interface cho Allowance
 */
public interface AllowanceService {
    
    /**
     * Tạo allowance mới
     */
    AllowanceResponse createAllowance(CreateAllowanceRequest request);
    
    /**
     * Lấy tất cả allowances
     */
    List<AllowanceResponse> getAllAllowances();
    
    /**
     * Lấy allowance theo ID
     */
    AllowanceResponse getAllowanceById(Long id);
    
    /**
     * Cập nhật allowance
     */
    AllowanceResponse updateAllowance(Long id, com.godteam.services.payrollservice.dto.request.UpdateAllowanceRequest request);
    
    /**
     * Xóa allowance (soft delete)
     */
    void deleteAllowance(Long id);
}


