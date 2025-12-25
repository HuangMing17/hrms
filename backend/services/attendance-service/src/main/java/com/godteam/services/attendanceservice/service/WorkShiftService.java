package com.godteam.services.attendanceservice.service;

import com.godteam.services.attendanceservice.dto.response.WorkShiftResponse;

import java.util.List;

/**
 * Service interface cho WorkShift Management
 */
public interface WorkShiftService {

    /**
     * Lấy tất cả work shifts active
     */
    List<WorkShiftResponse> getAllActiveWorkShifts();

    /**
     * Lấy work shift theo ID
     */
    WorkShiftResponse getWorkShiftById(Long id);

    /**
     * Lấy work shift theo name
     */
    WorkShiftResponse getWorkShiftByName(String name);
}

