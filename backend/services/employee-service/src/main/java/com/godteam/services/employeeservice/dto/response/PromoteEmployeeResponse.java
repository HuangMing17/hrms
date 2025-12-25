package com.godteam.services.employeeservice.dto.response;

import java.util.Set;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Response trả về sau khi thăng chức và (nếu cần) cấp tài khoản hệ thống.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PromoteEmployeeResponse {
    private EmployeeResponse employee;
    private boolean accountCreated;
    private String username;
    private String passwordResetLink;
    private Set<String> assignedRoles;
}



