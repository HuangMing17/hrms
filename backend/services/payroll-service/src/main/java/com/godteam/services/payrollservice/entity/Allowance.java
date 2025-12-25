package com.godteam.services.payrollservice.entity;

import com.godteam.services.payrollservice.enums.AllowanceType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Entity đại diện cho phụ cấp
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Entity
@Table(name = "allowances")
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Allowance extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AllowanceType type;

    @Column(precision = 15, scale = 2, nullable = false)
    private BigDecimal amount;

    @Column(name = "is_taxable", nullable = false)
    @Builder.Default
    private Boolean taxable = true;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean active = true;
}
