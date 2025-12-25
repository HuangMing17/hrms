package com.godteam.services.employeeservice.dto.request;

import jakarta.validation.constraints.NotNull;
import java.util.Set;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request dùng để thăng chức nhân viên và cấp quyền truy cập hệ thống.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PromoteEmployeeRequest {

    /**
     * Vị trí mới (ví dụ trưởng phòng).
     */
    @NotNull(message = "New position id is required")
    private Long newPositionId;

    /**
     * Phòng ban mới (nếu thay đổi).
     */
    private Long newDepartmentId;

    /**
     * Quản lý sẽ quản trị nhân sự này (nếu cần).
     */
    private Long newManagerId;

    /**
     * Danh sách role cần cấp khi tạo tài khoản. Mặc định: MANAGER.
     */
    private Set<String> roles;

    /**
     * Có cần tự động tạo tài khoản đăng nhập hay không. Mặc định: true.
     */
    private Boolean provisionSystemAccount;
}



