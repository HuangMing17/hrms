package com.godteam.services.payrollservice.repository;

import com.godteam.services.payrollservice.entity.EmployeeAllowance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

/**
 * Repository cho EmployeeAllowance entity
 */
@Repository
public interface EmployeeAllowanceRepository extends JpaRepository<EmployeeAllowance, Long> {

    /**
     * Lấy tất cả phụ cấp đang hiệu lực của nhân viên tại một ngày cụ thể
     */
    @Query("SELECT ea FROM EmployeeAllowance ea " +
           "WHERE ea.employeeId = :employeeId " +
           "AND ea.effectiveDate <= :referenceDate " +
           "AND (ea.endDate IS NULL OR ea.endDate >= :referenceDate) " +
           "AND (ea.deleted = false OR ea.deleted IS NULL) " +
           "AND ea.allowance.active = true")
    List<EmployeeAllowance> findActiveAllowancesByEmployeeAndDate(
        @Param("employeeId") Long employeeId,
        @Param("referenceDate") LocalDate referenceDate
    );

    /**
     * Lấy tất cả phụ cấp của nhân viên
     */
    @Query("SELECT ea FROM EmployeeAllowance ea " +
           "WHERE ea.employeeId = :employeeId " +
           "AND (ea.deleted = false OR ea.deleted IS NULL) " +
           "ORDER BY ea.effectiveDate DESC")
    List<EmployeeAllowance> findByEmployeeId(@Param("employeeId") Long employeeId);
}


