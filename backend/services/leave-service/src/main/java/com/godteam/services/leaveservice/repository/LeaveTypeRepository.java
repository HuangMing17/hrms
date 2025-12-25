package com.godteam.services.leaveservice.repository;

import com.godteam.services.leaveservice.entity.LeaveType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository cho LeaveType entity
 */
@Repository
public interface LeaveTypeRepository extends JpaRepository<LeaveType, Long> {

    @Query("SELECT lt FROM LeaveType lt WHERE lt.name = :name AND (lt.deleted = false OR lt.deleted IS NULL)")
    Optional<LeaveType> findByName(@Param("name") String name);

    @Query("SELECT lt FROM LeaveType lt WHERE lt.code = :code AND (lt.deleted = false OR lt.deleted IS NULL)")
    Optional<LeaveType> findByCode(@Param("code") String code);

    @Query("SELECT lt FROM LeaveType lt WHERE lt.active = true AND (lt.deleted = false OR lt.deleted IS NULL)")
    List<LeaveType> findActiveLeaveTypes();

    @Query("SELECT lt FROM LeaveType lt WHERE lt.isPaid = :isPaid AND (lt.deleted = false OR lt.deleted IS NULL)")
    List<LeaveType> findByIsPaid(@Param("isPaid") Boolean isPaid);

    @Query("SELECT COUNT(lt) > 0 FROM LeaveType lt WHERE lt.code = :code AND (lt.deleted = false OR lt.deleted IS NULL)")
    boolean existsByCode(@Param("code") String code);
}

