package com.godteam.services.employeeservice.dto.request;

import com.godteam.services.employeeservice.enums.EmployeeStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * DTO cho internal API cập nhật trạng thái nhân viên
 */
@Data
public class UpdateEmployeeStatusRequest {

    @NotNull(message = "Status is required")
    private EmployeeStatus status;

    private String note;
}

