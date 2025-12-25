package com.godteam.services.employeeservice.dto.response;

import com.godteam.services.employeeservice.dto.request.CreateEmployeeRequest;
import com.godteam.services.employeeservice.enums.Gender;
import com.godteam.services.employeeservice.enums.MaritalStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

/**
 * DTO cho kết quả parse CV từ Gemini AI Vision API
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CVParseResult {

    // Basic Information
    private String firstName;
    private String lastName;
    private String email;
    private String phone;
    private String address;
    private LocalDate birthDate;
    private String nationalId;
    private Gender gender;
    private MaritalStatus maritalStatus;

    // Education
    private String educationLevel; // Ví dụ: "Đại học", "Cao đẳng"
    private String educationMajor; // Ví dụ: "Quản trị kinh doanh"
    private String educationSchool; // Tên trường
    private Integer educationGraduationYear;

    // Experience
    private Integer yearsOfExperience;
    private List<ExperienceItem> previousExperience;

    // Skills & Languages
    private List<String> skills;
    private List<LanguageItem> languages;
    private List<String> certifications;

    // Additional
    private String bio; // Tóm tắt CV
    private String linkedinUrl;
    private String portfolioUrl;

    // Avatar extracted from CV
    private String avatarImageBase64; // Base64 encoded image (data:image/jpeg;base64,...)
    private String avatarImageFormat; // "jpeg", "png", etc.

    // Confidence score từ AI
    private Double confidence; // 0.0 - 1.0

    /**
     * Map sang CreateEmployeeRequest (cần user điền thêm một số fields như hireDate, departmentId, positionId)
     */
    public CreateEmployeeRequest toCreateEmployeeRequest() {
        CreateEmployeeRequest.CreateEmployeeRequestBuilder builder = CreateEmployeeRequest.builder()
                .firstName(this.firstName)
                .lastName(this.lastName)
                .email(this.email)
                .phone(this.phone)
                .address(this.address)
                .birthDate(this.birthDate)
                .nationalId(this.nationalId)
                .gender(this.gender)
                .maritalStatus(this.maritalStatus)
                .educationLevel(this.educationLevel)
                .educationMajor(this.educationMajor)
                .educationSchool(this.educationSchool)
                .educationGraduationYear(this.educationGraduationYear)
                .yearsOfExperience(this.yearsOfExperience)
                .bio(this.bio)
                .linkedinUrl(this.linkedinUrl)
                .portfolioUrl(this.portfolioUrl);

        // Convert lists to JSON strings
        if (this.previousExperience != null && !this.previousExperience.isEmpty()) {
            try {
                com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
                builder.previousExperience(mapper.writeValueAsString(this.previousExperience));
            } catch (Exception e) {
                // Ignore if conversion fails
            }
        }

        if (this.skills != null && !this.skills.isEmpty()) {
            try {
                com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
                builder.skills(mapper.writeValueAsString(this.skills));
            } catch (Exception e) {
                // Ignore if conversion fails
            }
        }

        if (this.languages != null && !this.languages.isEmpty()) {
            try {
                com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
                builder.languages(mapper.writeValueAsString(this.languages));
            } catch (Exception e) {
                // Ignore if conversion fails
            }
        }

        if (this.certifications != null && !this.certifications.isEmpty()) {
            try {
                com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
                builder.certifications(mapper.writeValueAsString(this.certifications));
            } catch (Exception e) {
                // Ignore if conversion fails
            }
        }

        return builder.build();
    }

    /**
     * Helper class cho kinh nghiệm làm việc
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ExperienceItem {
        private String company;
        private String position;
        private String duration; // "2020-2023" or "2 years"
        private String description;
    }

    /**
     * Helper class cho ngôn ngữ
     */
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class LanguageItem {
        private String language;
        private String level; // "Basic", "Intermediate", "Advanced", "Native"
    }
}

