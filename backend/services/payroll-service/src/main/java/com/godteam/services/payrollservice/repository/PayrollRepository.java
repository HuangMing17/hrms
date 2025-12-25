package com.godteam.services.payrollservice.repository;

import com.godteam.services.payrollservice.entity.Payroll;
import com.godteam.services.payrollservice.enums.PayrollStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository cho Payroll entity
 */
@Repository
public interface PayrollRepository extends JpaRepository<Payroll, Long> {

    @Query("SELECT p FROM Payroll p WHERE p.employeeId = :employeeId AND " +
           "p.payPeriodMonth = :payPeriodMonth AND p.payPeriodYear = :payPeriodYear AND " +
           "(p.deleted = false OR p.deleted IS NULL)")
    Optional<Payroll> findByEmployeeIdAndPayPeriodMonthAndPayPeriodYear(
            @Param("employeeId") Long employeeId,
            @Param("payPeriodMonth") Integer payPeriodMonth,
            @Param("payPeriodYear") Integer payPeriodYear);

    @Query("SELECT p FROM Payroll p WHERE p.employeeId = :employeeId AND (p.deleted = false OR p.deleted IS NULL) ORDER BY p.payPeriodYear DESC, p.payPeriodMonth DESC")
    List<Payroll> findByEmployeeId(@Param("employeeId") Long employeeId);

    @Query("SELECT p FROM Payroll p WHERE p.payPeriodMonth = :payPeriodMonth AND p.payPeriodYear = :payPeriodYear AND (p.deleted = false OR p.deleted IS NULL)")
    List<Payroll> findByPayPeriodMonthAndPayPeriodYear(
            @Param("payPeriodMonth") Integer payPeriodMonth,
            @Param("payPeriodYear") Integer payPeriodYear);

    @Query("SELECT p FROM Payroll p WHERE p.status = :status AND (p.deleted = false OR p.deleted IS NULL)")
    List<Payroll> findByStatus(@Param("status") PayrollStatus status);

    @Query("SELECT p FROM Payroll p WHERE p.employeeId = :employeeId AND p.status = :status AND (p.deleted = false OR p.deleted IS NULL)")
    List<Payroll> findByEmployeeIdAndStatus(@Param("employeeId") Long employeeId, @Param("status") PayrollStatus status);

    @Query("SELECT p FROM Payroll p WHERE " +
           "(:employeeId IS NULL OR p.employeeId = :employeeId) AND " +
           "(:status IS NULL OR p.status = :status) AND " +
           "(:payPeriodMonth IS NULL OR p.payPeriodMonth = :payPeriodMonth) AND " +
           "(:payPeriodYear IS NULL OR p.payPeriodYear = :payPeriodYear) AND " +
           "(p.deleted = false OR p.deleted IS NULL) " +
           "ORDER BY p.payPeriodYear DESC, p.payPeriodMonth DESC")
    Page<Payroll> searchPayrolls(@Param("employeeId") Long employeeId,
                                  @Param("status") PayrollStatus status,
                                  @Param("payPeriodMonth") Integer payPeriodMonth,
                                  @Param("payPeriodYear") Integer payPeriodYear,
                                  Pageable pageable);

    @Query("SELECT p FROM Payroll p WHERE " +
           "p.payPeriodMonth = :payPeriodMonth AND p.payPeriodYear = :payPeriodYear AND " +
           "p.status = 'DRAFT' AND (p.deleted = false OR p.deleted IS NULL)")
    List<Payroll> findUnprocessedPayrolls(@Param("payPeriodMonth") Integer payPeriodMonth,
                                           @Param("payPeriodYear") Integer payPeriodYear);
}

