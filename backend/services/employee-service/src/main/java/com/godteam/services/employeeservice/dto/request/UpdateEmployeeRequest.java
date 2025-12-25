package com.godteam.services.employeeservice.dto.request;

import com.godteam.services.employeeservice.enums.EmployeeStatus;
import com.godteam.services.employeeservice.enums.Gender;
import com.godteam.services.employeeservice.enums.MaritalStatus;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * DTO cho request cập nhật nhân viên
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UpdateEmployeeRequest {

    @Size(max = 50, message = "First name must not exceed 50 characters")
    private String firstName;

    @Size(max = 50, message = "Last name must not exceed 50 characters")
    private String lastName;

    @Email(message = "Email should be valid")
    @Size(max = 100, message = "Email must not exceed 100 characters")
    private String email;

    @Size(max = 20, message = "Phone must not exceed 20 characters")
    private String phone;

    @Size(max = 500, message = "Address must not exceed 500 characters")
    private String address;

    private LocalDate birthDate;

    @Size(max = 20, message = "National ID must not exceed 20 characters")
    private String nationalId;

    private Gender gender;

    private MaritalStatus maritalStatus;

    private LocalDate hireDate;

    private LocalDate terminationDate;

    private EmployeeStatus status;

    @Size(max = 500, message = "Avatar URL must not exceed 500 characters")
    private String avatarUrl;

    @Size(max = 100, message = "Emergency contact must not exceed 100 characters")
    private String emergencyContact;

    @Size(max = 20, message = "Emergency phone must not exceed 20 characters")
    private String emergencyPhone;

    // External service IDs
    private Long departmentId;
    private Long positionId;
    private Long managerId;
    private Long workShiftId;

    // CV/Resume Fields (optional)
    @Size(max = 100, message = "Education level must not exceed 100 characters")
    private String educationLevel;

    @Size(max = 200, message = "Education major must not exceed 200 characters")
    private String educationMajor;

    @Size(max = 200, message = "Education school must not exceed 200 characters")
    private String educationSchool;

    private Integer educationGraduationYear;

    private Integer yearsOfExperience;

    private String previousExperience; // JSON string

    private String skills; // JSON array string

    private String languages; // JSON array string

    private String certifications; // JSON array string

    private String bio; // Text summary

    @Size(max = 500, message = "LinkedIn URL must not exceed 500 characters")
    private String linkedinUrl;

    @Size(max = 500, message = "Portfolio URL must not exceed 500 characters")
    private String portfolioUrl;
}
