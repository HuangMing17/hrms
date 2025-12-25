package com.godteam.services.attendanceservice.repository;

import com.godteam.services.attendanceservice.entity.WorkSchedule;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface WorkScheduleRepository extends JpaRepository<WorkSchedule, Long> {

    boolean existsByEmployeeIdAndScheduleDateAndDeletedFalse(Long employeeId, LocalDate scheduleDate);

    @Query("""
            SELECT ws FROM WorkSchedule ws
            WHERE ws.deleted = false
              AND (:employeeId IS NULL OR ws.employeeId = :employeeId)
              AND (:departmentId IS NULL OR ws.departmentId = :departmentId)
              AND ws.scheduleDate BETWEEN :startDate AND :endDate
            """)
    Page<WorkSchedule> findSchedules(@Param("employeeId") Long employeeId,
                                     @Param("departmentId") Long departmentId,
                                     @Param("startDate") LocalDate startDate,
                                     @Param("endDate") LocalDate endDate,
                                     Pageable pageable);

    List<WorkSchedule> findByDeletedFalseAndEmployeeIdAndScheduleDateBetween(Long employeeId,
                                                                             LocalDate startDate,
                                                                             LocalDate endDate);
}

