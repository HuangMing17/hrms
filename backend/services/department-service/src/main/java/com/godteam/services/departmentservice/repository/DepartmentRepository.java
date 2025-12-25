package com.godteam.services.departmentservice.repository;

import com.godteam.services.departmentservice.entity.Department;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository cho Department entity
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Repository
public interface DepartmentRepository extends JpaRepository<Department, Long> {

    /**
     * Tìm department theo code (không bao gồm deleted)
     */
    @Query("SELECT d FROM Department d WHERE d.code = :code AND (d.deleted = false OR d.deleted IS NULL)")
    Optional<Department> findByCode(@Param("code") String code);

    /**
     * Tìm tất cả departments không bị xóa
     */
    @Query("SELECT d FROM Department d WHERE d.deleted = false OR d.deleted IS NULL")
    List<Department> findAllActive();

    /**
     * Tìm departments theo parent department
     */
    @Query("SELECT d FROM Department d WHERE d.parentDepartmentId = :parentId AND (d.deleted = false OR d.deleted IS NULL)")
    List<Department> findByParentDepartmentId(@Param("parentId") Long parentId);

    /**
     * Tìm departments theo manager
     */
    @Query("SELECT d FROM Department d WHERE d.managerId = :managerId AND (d.deleted = false OR d.deleted IS NULL)")
    List<Department> findByManagerId(@Param("managerId") Long managerId);

    /**
     * Tìm tất cả departments active
     */
    @Query("SELECT d FROM Department d WHERE d.active = true AND (d.deleted = false OR d.deleted IS NULL)")
    List<Department> findActiveDepartments();

    /**
     * Kiểm tra code đã tồn tại chưa
     */
    @Query("SELECT COUNT(d) > 0 FROM Department d WHERE d.code = :code AND (d.deleted = false OR d.deleted IS NULL)")
    boolean existsByCode(@Param("code") String code);

    /**
     * Tìm kiếm departments theo tên
     */
    @Query("SELECT d FROM Department d WHERE " +
           "LOWER(d.name) LIKE LOWER(CONCAT('%', :keyword, '%')) AND " +
           "(d.deleted = false OR d.deleted IS NULL)")
    List<Department> searchByName(@Param("keyword") String keyword);
}

