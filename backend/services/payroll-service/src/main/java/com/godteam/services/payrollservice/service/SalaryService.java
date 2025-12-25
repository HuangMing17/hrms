package com.godteam.services.payrollservice.service;

import com.godteam.services.payrollservice.dto.request.CreateSalaryRequest;
import com.godteam.services.payrollservice.dto.request.UpdateSalaryRequest;
import com.godteam.services.payrollservice.dto.response.SalaryResponse;

import java.util.List;

/**
 * Service interface cho Salary Management
 */
public interface SalaryService {

    /**
     * Lấy lương hiện tại của nhân viên
     */
    SalaryResponse getCurrentSalaryByEmployee(Long employeeId);

    /**
     * Lấy lịch sử lương của nhân viên
     */
    List<SalaryResponse> getSalaryHistoryByEmployee(Long employeeId);

    /**
     * Tạo salary record mới cho nhân viên
     * Tự động deactivate salary cũ nếu có
     */
    SalaryResponse createSalary(Long employeeId, CreateSalaryRequest request);

    /**
     * Cập nhật thông tin salary
     */
    SalaryResponse updateSalary(Long id, UpdateSalaryRequest request);

    /**
     * Xóa salary (soft delete)
     */
    void deleteSalary(Long id);

    /**
     * Tự động tạo salary từ baseSalary (dùng cho internal API khi Employee Service tạo nhân viên/gán chức vụ)
     * Nếu nhân viên đã có salary active thì không tạo mới
     */
    SalaryResponse autoCreateSalaryFromBaseSalary(Long employeeId, java.math.BigDecimal baseSalary);

    /**
     * Cập nhật salary khi thăng chức nhân viên
     * So sánh baseSalary cũ vs mới, chỉ tạo salary mới nếu khác
     * Deactivate salary cũ với endDate = effectiveDate - 1 ngày
     * 
     * @param employeeId ID của employee
     * @param newBaseSalary Base salary mới từ position mới
     * @param effectiveDate Ngày có hiệu lực của salary mới (thường là ngày đầu tháng sau)
     * @return SalaryResponse của salary mới nếu tạo, null nếu baseSalary không thay đổi
     */
    SalaryResponse updateSalaryOnPromotion(Long employeeId, java.math.BigDecimal newBaseSalary, java.time.LocalDate effectiveDate);
}

