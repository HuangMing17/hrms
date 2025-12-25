package com.godteam.services.employeeservice.entity;

import com.godteam.services.employeeservice.enums.EmployeeStatus;
import com.godteam.services.employeeservice.enums.Gender;
import com.godteam.services.employeeservice.enums.MaritalStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Entity đại diện cho nhân viên
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Entity
@Table(name = "employees")
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Employee extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "employee_code", unique = true, nullable = false, length = 20)
    private String employeeCode;

    @Column(name = "first_name", nullable = false, length = 50)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 50)
    private String lastName;

    @Column(unique = true, nullable = false, length = 100)
    private String email;

    @Column(length = 20)
    private String phone;

    @Column(length = 500)
    private String address;

    @Column(name = "birth_date")
    private LocalDate birthDate;

    @Column(name = "national_id", unique = true, length = 20)
    private String nationalId;

    @Enumerated(EnumType.STRING)
    private Gender gender;

    @Enumerated(EnumType.STRING)
    @Column(name = "marital_status")
    private MaritalStatus maritalStatus;

    @Column(name = "hire_date", nullable = false)
    private LocalDate hireDate;

    @Column(name = "termination_date")
    private LocalDate terminationDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EmployeeStatus status = EmployeeStatus.ACTIVE;

    @Column(name = "avatar_url", length = 500)
    private String avatarUrl;

    @Column(name = "emergency_contact", length = 100)
    private String emergencyContact;

    @Column(name = "emergency_phone", length = 20)
    private String emergencyPhone;

    // External service IDs (không dùng JPA relationships)
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "department_id")
    private Long departmentId;

    @Column(name = "position_id")
    private Long positionId;

    @Column(name = "manager_id")
    private Long managerId; // Self-referencing for hierarchy

    @Column(name = "work_shift_id")
    private Long workShiftId;

    // Denormalized fields (từ department-service) để tăng tính độc lập
    @Column(name = "department_name", length = 200)
    private String departmentName; // Denormalized từ department-service

    @Column(name = "position_title", length = 200)
    private String positionTitle; // Denormalized từ department-service

    @Column(name = "position_code", length = 50)
    private String positionCode; // Denormalized từ department-service

    @Column(name = "position_title_updated_at")
    private java.time.LocalDateTime positionTitleUpdatedAt; // Track khi nào sync lần cuối

    // KPI Fields (đơn giản, phù hợp shop mỹ phẩm)
    @Column(name = "sales_target", precision = 15, scale = 2)
    private java.math.BigDecimal salesTarget; // Mục tiêu doanh số tháng

    @Column(name = "current_sales", precision = 15, scale = 2)
    private java.math.BigDecimal currentSales; // Doanh số hiện tại

    @Column(name = "attendance_rate", precision = 5, scale = 2)
    private java.math.BigDecimal attendanceRate; // Tỷ lệ chấm công (%)

    @Column(name = "customer_satisfaction_score", precision = 3, scale = 2)
    private java.math.BigDecimal customerSatisfactionScore; // Điểm hài lòng khách hàng (1-5)

    @Column(name = "kpi_rating", precision = 5, scale = 2)
    private java.math.BigDecimal kpiRating; // Điểm KPI tổng hợp (tự động tính)

    @Column(name = "kpi_updated_at")
    private java.time.LocalDateTime kpiUpdatedAt; // Lần cập nhật KPI cuối

    // CV/Resume Fields (từ CV parsing)
    @Column(name = "education_level", length = 100)
    private String educationLevel; // Ví dụ: "Đại học", "Cao đẳng", "Trung cấp"

    @Column(name = "education_major", length = 200)
    private String educationMajor; // Ví dụ: "Quản trị kinh doanh", "Marketing"

    @Column(name = "education_school", length = 200)
    private String educationSchool; // Tên trường

    @Column(name = "education_graduation_year")
    private Integer educationGraduationYear; // Năm tốt nghiệp

    @Column(name = "years_of_experience")
    private Integer yearsOfExperience; // Tổng số năm kinh nghiệm

    @Column(name = "previous_experience", columnDefinition = "TEXT")
    private String previousExperience; // JSON format: [{"company": "...", "position": "...", "duration": "...", "description": "..."}]

    @Column(name = "skills", columnDefinition = "TEXT")
    private String skills; // JSON array: ["Giao tiếp", "Bán hàng", "Chăm sóc khách hàng"]

    @Column(name = "languages", columnDefinition = "TEXT")
    private String languages; // JSON array: [{"language": "Tiếng Anh", "level": "Trung cấp"}]

    @Column(name = "certifications", columnDefinition = "TEXT")
    private String certifications; // JSON array: ["Chứng chỉ bán hàng", "Chứng chỉ chăm sóc khách hàng"]

    @Column(name = "bio", columnDefinition = "TEXT")
    private String bio; // Tóm tắt về nhân viên từ CV

    @Column(name = "linkedin_url", length = 500)
    private String linkedinUrl;

    @Column(name = "portfolio_url", length = 500)
    private String portfolioUrl;

    /**
     * Lấy tên đầy đủ theo cách Việt Nam (họ trước, tên sau)
     * Ví dụ: lastName="Trần", firstName="Thu Giang" → "Trần Thu Giang"
     */
    public String getFullName() {
        if (lastName == null && firstName == null) return "";
        if (lastName == null) return firstName;
        if (firstName == null) return lastName;
        return lastName + " " + firstName;
    }
}
