package com.godteam.services.attendanceservice.service;

import com.godteam.services.attendanceservice.dto.request.CheckInRequest;
import com.godteam.services.attendanceservice.dto.request.CheckOutRequest;
import com.godteam.services.attendanceservice.dto.request.CreateManualAttendanceRequest;
import com.godteam.services.attendanceservice.dto.response.AttendanceResponse;
import com.godteam.services.attendanceservice.dto.response.AttendanceSummaryResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;

/**
 * Service interface cho Attendance Management
 */
public interface AttendanceService {

    /**
     * Check-in nhân viên
     */
    AttendanceResponse checkIn(Long employeeId, CheckInRequest request);

    /**
     * Check-out nhân viên
     */
    AttendanceResponse checkOut(Long employeeId, CheckOutRequest request);

    /**
     * Tạo bản ghi chấm công thủ công
     */
    AttendanceResponse createManualAttendance(CreateManualAttendanceRequest request);

    /**
     * Lấy thông tin chấm công theo ID
     */
    AttendanceResponse getAttendanceById(Long id);

    /**
     * Lấy chấm công của nhân viên trong ngày
     */
    AttendanceResponse getTodayAttendance(Long employeeId, LocalDate date);

    /**
     * Lấy lịch sử chấm công của nhân viên
     */
    Page<AttendanceResponse> getEmployeeAttendanceHistory(Long employeeId, LocalDate startDate,
            LocalDate endDate, Pageable pageable);

    /**
     * Lấy báo cáo chấm công theo phòng ban
     */
    Page<AttendanceResponse> getAttendanceReport(Long departmentId, LocalDate startDate,
            LocalDate endDate, Pageable pageable);

    /**
     * Lấy tổng quan chấm công của nhân viên
     */
    AttendanceSummaryResponse getEmployeeAttendanceSummary(Long employeeId, int month, int year);

    /**
     * Cập nhật bản ghi chấm công
     */
    AttendanceResponse updateAttendance(Long id, CreateManualAttendanceRequest request);

    /**
     * Xóa bản ghi chấm công (soft delete)
     */
    void deleteAttendance(Long id);

    /**
     * Kiểm tra nhân viên đã check-in trong ngày chưa
     */
    boolean hasCheckedInToday(Long employeeId, LocalDate date);

    /**
     * Kiểm tra nhân viên đã check-out trong ngày chưa
     */
    boolean hasCheckedOutToday(Long employeeId, LocalDate date);
}
