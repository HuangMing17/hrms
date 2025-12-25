package com.godteam.services.departmentservice.repository;

import com.godteam.services.departmentservice.entity.Position;
import com.godteam.services.departmentservice.enums.PositionLevel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository cho Position entity
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Repository
public interface PositionRepository extends JpaRepository<Position, Long> {

    /**
     * Tìm position theo code (không bao gồm deleted)
     */
    @Query("SELECT p FROM Position p WHERE p.code = :code AND (p.deleted = false OR p.deleted IS NULL)")
    Optional<Position> findByCode(@Param("code") String code);

    /**
     * Tìm positions theo department
     */
    @Query("SELECT p FROM Position p WHERE p.departmentId = :departmentId AND (p.deleted = false OR p.deleted IS NULL)")
    List<Position> findByDepartmentId(@Param("departmentId") Long departmentId);

    /**
     * Tìm positions theo level
     */
    @Query("SELECT p FROM Position p WHERE p.level = :level AND (p.deleted = false OR p.deleted IS NULL)")
    List<Position> findByLevel(@Param("level") PositionLevel level);

    /**
     * Tìm tất cả positions active
     */
    @Query("SELECT p FROM Position p WHERE p.active = true AND (p.deleted = false OR p.deleted IS NULL)")
    List<Position> findActivePositions();

    /**
     * Kiểm tra code đã tồn tại chưa
     */
    @Query("SELECT COUNT(p) > 0 FROM Position p WHERE p.code = :code AND (p.deleted = false OR p.deleted IS NULL)")
    boolean existsByCode(@Param("code") String code);

    /**
     * Tìm kiếm positions theo title
     */
    @Query("SELECT p FROM Position p WHERE " +
           "LOWER(p.title) LIKE LOWER(CONCAT('%', :keyword, '%')) AND " +
           "(p.deleted = false OR p.deleted IS NULL)")
    List<Position> searchByTitle(@Param("keyword") String keyword);
}

