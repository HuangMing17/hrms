package com.godteam.services.departmentservice.entity;

import com.godteam.services.departmentservice.enums.PositionLevel;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Entity đại diện cho vị trí/chức vụ
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Entity
@Table(name = "positions")
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Position extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String title;

    @Column(unique = true, nullable = false, length = 20)
    private String code;

    @Column(length = 500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PositionLevel level;

    @Column(name = "base_salary", precision = 15, scale = 2)
    private BigDecimal baseSalary;

    // External service ID
    @Column(name = "department_id")
    private Long departmentId;

    @Column(nullable = false)
    @Builder.Default
    private Boolean active = true;
}

