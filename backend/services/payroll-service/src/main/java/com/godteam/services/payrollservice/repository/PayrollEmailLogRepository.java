package com.godteam.services.payrollservice.repository;

import com.godteam.services.payrollservice.entity.PayrollEmailLog;
import com.godteam.services.payrollservice.entity.PayrollEmailLog.EmailStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository for PayrollEmailLog entity
 */
@Repository
public interface PayrollEmailLogRepository extends JpaRepository<PayrollEmailLog, Long> {

    /**
     * Tìm tất cả email logs của một payroll
     */
    List<PayrollEmailLog> findByPayrollIdOrderByCreatedAtDesc(Long payrollId);

    /**
     * Tìm email logs của một employee
     */
    Page<PayrollEmailLog> findByEmployeeIdOrderByCreatedAtDesc(Long employeeId, Pageable pageable);

    /**
     * Tìm email logs theo status
     */
    List<PayrollEmailLog> findByStatusOrderByCreatedAtDesc(EmailStatus status);

    /**
     * Tìm email logs failed để retry
     */
    @Query("SELECT e FROM PayrollEmailLog e WHERE e.status = 'FAILED' AND e.retryCount < :maxRetry ORDER BY e.createdAt DESC")
    List<PayrollEmailLog> findFailedEmailsForRetry(@Param("maxRetry") Integer maxRetry);

    /**
     * Tìm latest email log của một payroll
     */
    Optional<PayrollEmailLog> findFirstByPayrollIdOrderByCreatedAtDesc(Long payrollId);

    /**
     * Tìm email logs trong khoảng thời gian
     */
    @Query("SELECT e FROM PayrollEmailLog e WHERE e.createdAt BETWEEN :startDate AND :endDate ORDER BY e.createdAt DESC")
    List<PayrollEmailLog> findByDateRange(@Param("startDate") LocalDateTime startDate, 
                                           @Param("endDate") LocalDateTime endDate);

    /**
     * Đếm số email đã gửi thành công cho một payroll
     */
    Long countByPayrollIdAndStatus(Long payrollId, EmailStatus status);

    /**
     * Check xem payroll đã được gửi email chưa
     */
    boolean existsByPayrollIdAndStatus(Long payrollId, EmailStatus status);
}

