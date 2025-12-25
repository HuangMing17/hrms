package com.godteam.services.payrollservice.repository;

import com.godteam.services.payrollservice.entity.Allowance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository cho Allowance entity
 */
@Repository
public interface AllowanceRepository extends JpaRepository<Allowance, Long> {

    @Query("SELECT a FROM Allowance a WHERE a.active = true AND (a.deleted = false OR a.deleted IS NULL)")
    List<Allowance> findActiveAllowances();
}

