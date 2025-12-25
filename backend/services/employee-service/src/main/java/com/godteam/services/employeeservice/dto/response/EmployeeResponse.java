package com.godteam.services.employeeservice.dto.response;

import com.godteam.services.employeeservice.enums.EmployeeStatus;
import com.godteam.services.employeeservice.enums.Gender;
import com.godteam.services.employeeservice.enums.MaritalStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * DTO cho response thông tin nhân viên
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmployeeResponse {

    private Long id;
    private String employeeCode;
    private String firstName;
    private String lastName;
    private String fullName;
    private String email;
    private String phone;
    private String address;
    private LocalDate birthDate;
    private String nationalId;
    private Gender gender;
    private MaritalStatus maritalStatus;
    private LocalDate hireDate;
    private LocalDate terminationDate;
    private EmployeeStatus status;
    private String avatarUrl;
    private String emergencyContact;
    private String emergencyPhone;

    // External service IDs
    private Long userId;
    private Long departmentId;
    private Long positionId;
    private Long managerId;
    private Long workShiftId;

    // Denormalized fields (từ department-service) để frontend không cần gọi thêm API
    private String departmentName;
    private String positionTitle;
    private String positionCode;

    // KPI Fields
    private java.math.BigDecimal salesTarget;
    private java.math.BigDecimal currentSales;
    private java.math.BigDecimal attendanceRate;
    private java.math.BigDecimal customerSatisfactionScore;
    private java.math.BigDecimal kpiRating;
    private LocalDateTime kpiUpdatedAt;

    // CV/Resume Fields
    private String educationLevel;
    private String educationMajor;
    private String educationSchool;
    private Integer educationGraduationYear;
    private Integer yearsOfExperience;
    private String previousExperience; // JSON string
    private String skills; // JSON array string
    private String languages; // JSON array string
    private String certifications; // JSON array string
    private String bio;
    private String linkedinUrl;
    private String portfolioUrl;

    // Audit fields
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

