package com.godteam.services.attendanceservice.repository;

import com.godteam.services.attendanceservice.entity.Attendance;
import com.godteam.services.attendanceservice.enums.AttendanceStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Repository cho Attendance entity
 */
@Repository
public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    @Query("SELECT a FROM Attendance a WHERE a.employeeId = :employeeId AND a.attendanceDate = :attendanceDate AND (a.deleted = false OR a.deleted IS NULL)")
    Optional<Attendance> findByEmployeeIdAndAttendanceDate(@Param("employeeId") Long employeeId, @Param("attendanceDate") LocalDate attendanceDate);

    @Query("SELECT a FROM Attendance a WHERE a.employeeId = :employeeId AND a.attendanceDate BETWEEN :startDate AND :endDate AND (a.deleted = false OR a.deleted IS NULL) ORDER BY a.attendanceDate DESC")
    List<Attendance> findByEmployeeIdAndAttendanceDateBetween(@Param("employeeId") Long employeeId, @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);

    @Query("SELECT a FROM Attendance a WHERE a.attendanceDate = :attendanceDate AND (a.deleted = false OR a.deleted IS NULL)")
    List<Attendance> findByAttendanceDate(@Param("attendanceDate") LocalDate attendanceDate);

    @Query("SELECT a FROM Attendance a WHERE a.status = :status AND (a.deleted = false OR a.deleted IS NULL)")
    List<Attendance> findByStatus(@Param("status") AttendanceStatus status);

    @Query("SELECT a FROM Attendance a WHERE a.employeeId = :employeeId AND a.status = :status AND (a.deleted = false OR a.deleted IS NULL)")
    List<Attendance> findByEmployeeIdAndStatus(@Param("employeeId") Long employeeId, @Param("status") AttendanceStatus status);

    @Query("SELECT a FROM Attendance a WHERE " +
           "(:employeeId IS NULL OR a.employeeId = :employeeId) AND " +
           "(:status IS NULL OR a.status = :status) AND " +
           "a.attendanceDate BETWEEN :startDate AND :endDate AND " +
           "(a.deleted = false OR a.deleted IS NULL) " +
           "ORDER BY a.attendanceDate DESC")
    Page<Attendance> searchAttendance(@Param("employeeId") Long employeeId,
                                       @Param("status") AttendanceStatus status,
                                       @Param("startDate") LocalDate startDate,
                                       @Param("endDate") LocalDate endDate,
                                       Pageable pageable);

    @Query("SELECT a FROM Attendance a WHERE a.employeeId = :employeeId AND " +
           "YEAR(a.attendanceDate) = :year AND MONTH(a.attendanceDate) = :month AND " +
           "(a.deleted = false OR a.deleted IS NULL)")
    List<Attendance> findByEmployeeIdAndMonth(@Param("employeeId") Long employeeId,
                                               @Param("year") int year,
                                               @Param("month") int month);
}

