package com.godteam.services.payrollservice.repository;

import com.godteam.services.payrollservice.entity.Salary;
import com.godteam.services.payrollservice.enums.PayFrequency;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Repository cho Salary entity
 */
@Repository
public interface SalaryRepository extends JpaRepository<Salary, Long> {

    @Query("SELECT s FROM Salary s WHERE s.employeeId = :employeeId AND (s.deleted = false OR s.deleted IS NULL) ORDER BY s.effectiveDate DESC")
    List<Salary> findByEmployeeId(@Param("employeeId") Long employeeId);

    @Query("SELECT s FROM Salary s WHERE s.employeeId = :employeeId AND s.active = true AND (s.deleted = false OR s.deleted IS NULL)")
    Optional<Salary> findCurrentSalaryByEmployee(@Param("employeeId") Long employeeId);

    @Query("SELECT s FROM Salary s WHERE s.currency = :currency AND (s.deleted = false OR s.deleted IS NULL)")
    List<Salary> findByCurrency(@Param("currency") String currency);

    @Query("SELECT s FROM Salary s WHERE s.payFrequency = :payFrequency AND (s.deleted = false OR s.deleted IS NULL)")
    List<Salary> findByPayFrequency(@Param("payFrequency") PayFrequency payFrequency);

    @Query("SELECT s FROM Salary s WHERE s.effectiveDate <= :date AND (s.endDate IS NULL OR s.endDate >= :date) AND s.active = true AND (s.deleted = false OR s.deleted IS NULL)")
    List<Salary> findActiveSalariesByDate(@Param("date") LocalDate date);

    /**
     * Tìm các salary cần kích hoạt: có effectiveDate = date và đang inactive
     */
    @Query("SELECT s FROM Salary s WHERE s.effectiveDate = :date AND s.active = false AND (s.deleted = false OR s.deleted IS NULL)")
    List<Salary> findByEffectiveDateAndActiveFalse(@Param("date") LocalDate date);

    /**
     * Tìm các salary cần deactivate: có endDate = date và đang active
     */
    @Query("SELECT s FROM Salary s WHERE s.endDate = :date AND s.active = true AND (s.deleted = false OR s.deleted IS NULL)")
    List<Salary> findByEndDateAndActiveTrue(@Param("date") LocalDate date);
}

