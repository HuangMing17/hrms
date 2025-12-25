package com.godteam.authservice.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO cho response tạo user internal
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateUserInternalResponse {

    private Long userId;
    private String username;
    private String email;
    private String passwordResetLink; // Link để set password lần đầu
}

