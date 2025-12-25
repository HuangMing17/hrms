package com.godteam.services.departmentservice.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * Entity đại diện cho phòng ban
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Entity
@Table(name = "departments")
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Department extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(unique = true, nullable = false, length = 20)
    private String code;

    @Column(length = 500)
    private String description;

    // External service IDs (không dùng JPA relationships)
    @Column(name = "manager_id")
    private Long managerId; // Department head (Employee ID)

    @Column(name = "parent_department_id")
    private Long parentDepartmentId; // For nested departments

    @Column(nullable = false)
    @Builder.Default
    private Boolean active = true;
}

