package com.godteam.services.attendanceservice.repository;

import com.godteam.services.attendanceservice.entity.WorkShift;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository cho WorkShift entity
 */
@Repository
public interface WorkShiftRepository extends JpaRepository<WorkShift, Long> {

    @Query("SELECT w FROM WorkShift w WHERE w.name = :name AND (w.deleted = false OR w.deleted IS NULL)")
    Optional<WorkShift> findByName(@Param("name") String name);

    @Query("SELECT w FROM WorkShift w WHERE w.active = true AND (w.deleted = false OR w.deleted IS NULL)")
    List<WorkShift> findActiveWorkShifts();
}

