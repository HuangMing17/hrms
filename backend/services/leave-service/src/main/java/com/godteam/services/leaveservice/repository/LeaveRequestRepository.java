package com.godteam.services.leaveservice.repository;

import com.godteam.services.leaveservice.entity.LeaveRequest;
import com.godteam.services.leaveservice.enums.LeaveStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

/**
 * Repository cho LeaveRequest entity
 */
@Repository
public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {

       @Query("SELECT lr FROM LeaveRequest lr WHERE lr.employeeId = :employeeId AND (lr.deleted = false OR lr.deleted IS NULL) ORDER BY lr.startDate DESC")
       List<LeaveRequest> findByEmployeeId(@Param("employeeId") Long employeeId);

       @Query("SELECT lr FROM LeaveRequest lr WHERE lr.status = :status AND (lr.deleted = false OR lr.deleted IS NULL)")
       List<LeaveRequest> findByStatus(@Param("status") LeaveStatus status);

       @Query("SELECT lr FROM LeaveRequest lr WHERE lr.employeeId = :employeeId AND lr.status = :status AND (lr.deleted = false OR lr.deleted IS NULL)")
       List<LeaveRequest> findByEmployeeIdAndStatus(@Param("employeeId") Long employeeId,
                     @Param("status") LeaveStatus status);

       @Query("SELECT lr FROM LeaveRequest lr WHERE lr.approverId = :approverId AND (lr.deleted = false OR lr.deleted IS NULL)")
       List<LeaveRequest> findByApproverId(@Param("approverId") Long approverId);

       @Query("SELECT lr FROM LeaveRequest lr WHERE lr.approverId = :approverId AND lr.status = :status AND (lr.deleted = false OR lr.deleted IS NULL)")
       List<LeaveRequest> findByApproverIdAndStatus(@Param("approverId") Long approverId,
                     @Param("status") LeaveStatus status);

       @Query("SELECT lr FROM LeaveRequest lr WHERE " +
                     "(lr.startDate BETWEEN :startDate AND :endDate OR " +
                     "lr.endDate BETWEEN :startDate AND :endDate OR " +
                     "(lr.startDate <= :startDate AND lr.endDate >= :endDate)) AND " +
                     "(lr.deleted = false OR lr.deleted IS NULL)")
       List<LeaveRequest> findByDateRange(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

       @Query("SELECT lr FROM LeaveRequest lr WHERE " +
                     "(:employeeId IS NULL OR lr.employeeId = :employeeId) AND " +
                     "(:status IS NULL OR lr.status = :status) AND " +
                     "(:leaveTypeId IS NULL OR lr.leaveTypeId = :leaveTypeId) AND " +
                     "(:startDate IS NULL OR lr.startDate >= :startDate) AND " +
                     "(:endDate IS NULL OR lr.endDate <= :endDate) AND " +
                     "(lr.deleted = false OR lr.deleted IS NULL) " +
                     "ORDER BY lr.startDate DESC")
       Page<LeaveRequest> searchLeaveRequests(@Param("employeeId") Long employeeId,
                     @Param("status") LeaveStatus status,
                     @Param("leaveTypeId") Long leaveTypeId,
                     @Param("startDate") LocalDate startDate,
                     @Param("endDate") LocalDate endDate,
                     Pageable pageable);

       @Query("SELECT lr FROM LeaveRequest lr WHERE " +
                     "lr.employeeId = :employeeId AND " +
                     "lr.status IN ('APPROVED', 'PENDING') AND " +
                     "(:excludeId IS NULL OR lr.id != :excludeId) AND " +
                     "((lr.startDate <= :startDate AND lr.endDate >= :startDate) OR " +
                     "(lr.startDate <= :endDate AND lr.endDate >= :endDate) OR " +
                     "(lr.startDate >= :startDate AND lr.endDate <= :endDate)) AND " +
                     "(lr.deleted = false OR lr.deleted IS NULL)")
       List<LeaveRequest> findConflictingLeaveRequests(@Param("employeeId") Long employeeId,
                     @Param("startDate") LocalDate startDate,
                     @Param("endDate") LocalDate endDate,
                     @Param("excludeId") Long excludeId);

       @Query("SELECT lr FROM LeaveRequest lr WHERE " +
                     "lr.employeeId = :employeeId AND " +
                     "lr.status = 'APPROVED' AND " +
                     "lr.startDate BETWEEN :startDate AND :endDate AND " +
                     "(lr.deleted = false OR lr.deleted IS NULL)")
       List<LeaveRequest> findApprovedLeaveInPeriod(@Param("employeeId") Long employeeId,
                     @Param("startDate") LocalDate startDate,
                     @Param("endDate") LocalDate endDate);

       List<LeaveRequest> findByStatusAndEndDateBefore(LeaveStatus status, LocalDate date);

       boolean existsByEmployeeIdAndStatusAndEndDateGreaterThanEqual(Long employeeId,
                     LeaveStatus status,
                     LocalDate date);
}
