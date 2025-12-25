package com.godteam.services.employeeservice.dto.request;

import java.util.Set;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO để gọi auth-service tạo user
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateUserRequest {
    private String email;
    private String firstName;
    private String lastName;
    private String phoneNumber;
    @Builder.Default
    private Set<String> roles = java.util.Collections.emptySet();
}

