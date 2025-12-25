package com.godteam.services.payrollservice.service;

import com.godteam.services.payrollservice.dto.request.CalculatePayrollRequest;
import com.godteam.services.payrollservice.dto.response.PayrollPreviewResponse;
import com.godteam.services.payrollservice.dto.response.PayrollResponse;
import com.godteam.services.payrollservice.dto.response.PayrollSummaryResponse;
import com.godteam.services.payrollservice.enums.PayrollStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;

/**
 * Service interface cho Payroll Management
 */
public interface PayrollService {

    /**
     * Tính lương cho nhân viên hoặc phòng ban
     */
    List<PayrollResponse> calculatePayroll(CalculatePayrollRequest request);

    /**
     * Lương tạm tính (không ghi DB) cho tháng/năm hiện tại.
     */
    List<PayrollPreviewResponse> previewPayroll(int month, int year, Long departmentId);

    /**
     * Lấy thông tin bảng lương theo ID
     */
    PayrollResponse getPayrollById(Long id);

    /**
     * Lấy bảng lương của nhân viên theo tháng/năm
     */
    PayrollResponse getEmployeePayroll(Long employeeId, int month, int year);

    /**
     * Lấy lịch sử lương của nhân viên
     */
    Page<PayrollResponse> getEmployeePayrollHistory(Long employeeId, LocalDate startDate,
            LocalDate endDate, Pageable pageable);

    /**
     * Lấy báo cáo lương theo phòng ban
     */
    Page<PayrollResponse> getDepartmentPayrollReport(Long departmentId, int month, int year, Pageable pageable);

    /**
     * Lấy tổng quan lương theo tháng/năm
     */
    PayrollSummaryResponse getPayrollSummary(int month, int year, Long departmentId);

    /**
     * Phê duyệt bảng lương
     */
    PayrollResponse approvePayroll(Long id, Long approverId);

    /**
     * Hoàn tất thanh toán bảng lương
     */
    PayrollResponse completePayroll(Long id);

    /**
     * Cập nhật bảng lương
     */
    PayrollResponse updatePayroll(Long id, CalculatePayrollRequest request);

    /**
     * Xóa bảng lương (soft delete)
     */
    void deletePayroll(Long id);

    /**
     * Kiểm tra bảng lương đã tồn tại chưa
     */
    boolean payrollExists(Long employeeId, int month, int year);
}
