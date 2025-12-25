package com.godteam.services.leaveservice.service;

import com.godteam.services.leaveservice.dto.request.ApproveLeaveRequest;
import com.godteam.services.leaveservice.dto.request.CreateLeaveRequest;
import com.godteam.services.leaveservice.dto.response.LeaveBalanceResponse;
import com.godteam.services.leaveservice.dto.response.LeaveRequestResponse;
import com.godteam.services.leaveservice.enums.LeaveStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;

/**
 * Service interface cho Leave Request Management
 */
public interface LeaveRequestService {

    /**
     * Tạo đơn xin nghỉ phép
     */
    LeaveRequestResponse createLeaveRequest(Long employeeId, CreateLeaveRequest request);

    /**
     * Phê duyệt đơn nghỉ phép
     */
    LeaveRequestResponse approveLeaveRequest(Long id, Long approverId, ApproveLeaveRequest request);

    /**
     * Từ chối đơn nghỉ phép
     */
    LeaveRequestResponse rejectLeaveRequest(Long id, Long approverId, String reason);

    /**
     * Hủy đơn nghỉ phép
     */
    LeaveRequestResponse cancelLeaveRequest(Long id, Long employeeId);

    /**
     * Lấy thông tin đơn nghỉ phép theo ID
     */
    LeaveRequestResponse getLeaveRequestById(Long id);

    /**
     * Lấy danh sách đơn nghỉ phép của nhân viên
     */
    Page<LeaveRequestResponse> getEmployeeLeaveRequests(Long employeeId, LeaveStatus status, Pageable pageable);

    /**
     * Lấy danh sách đơn nghỉ phép cần phê duyệt
     */
    Page<LeaveRequestResponse> getPendingLeaveRequests(Long managerId, Pageable pageable);

    /**
     * Lấy tất cả đơn nghỉ phép (dành cho admin/HR)
     * @param status Filter theo status (null = tất cả)
     * @param pageable Pagination
     */
    Page<LeaveRequestResponse> getAllLeaveRequests(LeaveStatus status, Pageable pageable);

    /**
     * Lấy số dư nghỉ phép của nhân viên
     */
    List<LeaveBalanceResponse> getEmployeeLeaveBalance(Long employeeId, int year);

    /**
     * Kiểm tra xung đột lịch nghỉ
     */
    boolean hasConflictingLeave(Long employeeId, LocalDate startDate, LocalDate endDate);

    /**
     * Tính số ngày nghỉ
     */
    int calculateLeaveDays(LocalDate startDate, LocalDate endDate);

    /**
     * Cập nhật đơn nghỉ phép
     */
    LeaveRequestResponse updateLeaveRequest(Long id, CreateLeaveRequest request);

    /**
     * Xóa đơn nghỉ phép (soft delete)
     */
    void deleteLeaveRequest(Long id);
}

