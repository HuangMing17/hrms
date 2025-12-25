package com.godteam.services.leaveservice.repository;

import com.godteam.services.leaveservice.entity.LeaveBalance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository cho LeaveBalance entity
 */
@Repository
public interface LeaveBalanceRepository extends JpaRepository<LeaveBalance, Long> {

    @Query("SELECT lb FROM LeaveBalance lb WHERE lb.employeeId = :employeeId AND (lb.deleted = false OR lb.deleted IS NULL)")
    List<LeaveBalance> findByEmployeeId(@Param("employeeId") Long employeeId);

    @Query("SELECT lb FROM LeaveBalance lb WHERE lb.employeeId = :employeeId AND lb.leaveTypeId = :leaveTypeId AND (lb.deleted = false OR lb.deleted IS NULL)")
    Optional<LeaveBalance> findByEmployeeIdAndLeaveTypeId(@Param("employeeId") Long employeeId, @Param("leaveTypeId") Long leaveTypeId);

    @Query("SELECT lb FROM LeaveBalance lb WHERE lb.year = :year AND (lb.deleted = false OR lb.deleted IS NULL)")
    List<LeaveBalance> findByYear(@Param("year") int year);

    @Query("SELECT lb FROM LeaveBalance lb WHERE lb.employeeId = :employeeId AND lb.year = :year AND (lb.deleted = false OR lb.deleted IS NULL)")
    List<LeaveBalance> findByEmployeeIdAndYear(@Param("employeeId") Long employeeId, @Param("year") int year);

    @Query("SELECT lb FROM LeaveBalance lb WHERE lb.employeeId = :employeeId AND lb.remainingDays > 0 AND (lb.deleted = false OR lb.deleted IS NULL)")
    List<LeaveBalance> findRemainingBalancesByEmployee(@Param("employeeId") Long employeeId);
}

