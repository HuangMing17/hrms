package com.godteam.services.leaveservice.service;

import com.godteam.services.leaveservice.dto.response.LeaveTypeResponse;

import java.util.List;

/**
 * Service interface cho Leave Type Management
 */
public interface LeaveTypeService {

    /**
     * Lấy tất cả leave types active
     */
    List<LeaveTypeResponse> getAllActiveLeaveTypes();

    /**
     * Lấy leave type theo ID
     */
    LeaveTypeResponse getLeaveTypeById(Long id);

    /**
     * Lấy leave type theo code
     */
    LeaveTypeResponse getLeaveTypeByCode(String code);
}

