package com.godteam.services.payrollservice.repository;

import com.godteam.services.payrollservice.entity.Deduction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository cho Deduction entity
 */
@Repository
public interface DeductionRepository extends JpaRepository<Deduction, Long> {

    @Query("SELECT d FROM Deduction d WHERE d.active = true AND (d.deleted = false OR d.deleted IS NULL)")
    List<Deduction> findActiveDeductions();
}

