package com.godteam.services.payrollservice.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Entity đại diện cho phụ cấp được gán cho từng nhân viên
 * Mỗi nhân viên có thể có nhiều phụ cấp khác nhau
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Entity
@Table(name = "employee_allowances", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"employee_id", "allowance_id", "effective_date"})
})
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmployeeAllowance extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "employee_id", nullable = false)
    private Long employeeId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "allowance_id", nullable = false)
    private Allowance allowance;

    /**
     * Số tiền phụ cấp thực tế cho nhân viên này
     * Nếu null, sử dụng allowance.amount
     * 
     * Note: Field này được thêm để tương thích với schema hiện có trong DB
     * Trong tương lai nên chỉ dùng customAmount và lấy amount từ allowance
     */
    @Column(precision = 15, scale = 2)
    private BigDecimal customAmount;
    
    /**
     * Số tiền phụ cấp (deprecated - chỉ để tương thích với schema hiện có)
     * Nên sử dụng customAmount hoặc lấy từ allowance.amount
     */
    @Column(precision = 15, scale = 2)
    private BigDecimal amount;

    /**
     * Ngày hiệu lực của phụ cấp này
     */
    @Column(name = "effective_date", nullable = false)
    private LocalDate effectiveDate;

    /**
     * Ngày kết thúc (null = vô thời hạn)
     */
    @Column(name = "end_date")
    private LocalDate endDate;

    /**
     * Ghi chú
     */
    @Column(length = 500)
    private String notes;
}


