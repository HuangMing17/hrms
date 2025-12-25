package com.godteam.services.employeeservice.repository;

import com.godteam.services.employeeservice.entity.Employee;
import com.godteam.services.employeeservice.enums.EmployeeStatus;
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
 * Repository cho Employee entity
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Repository
public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    /**
     * Tìm nhân viên theo mã nhân viên (không bao gồm deleted)
     */
    @Query("SELECT e FROM Employee e WHERE e.employeeCode = :code AND (e.deleted = false OR e.deleted IS NULL)")
    Optional<Employee> findByEmployeeCode(@Param("code") String employeeCode);

    /**
     * Tìm nhân viên theo email (không bao gồm deleted)
     */
    @Query("SELECT e FROM Employee e WHERE e.email = :email AND (e.deleted = false OR e.deleted IS NULL)")
    Optional<Employee> findByEmail(@Param("email") String email);

    /**
     * Tìm nhân viên theo phòng ban
     */
    @Query("SELECT e FROM Employee e WHERE e.departmentId = :departmentId AND (e.deleted = false OR e.deleted IS NULL)")
    List<Employee> findByDepartmentId(@Param("departmentId") Long departmentId);

    /**
     * Tìm nhân viên theo vị trí
     */
    @Query("SELECT e FROM Employee e WHERE e.positionId = :positionId AND (e.deleted = false OR e.deleted IS NULL)")
    List<Employee> findByPositionId(@Param("positionId") Long positionId);

    /**
     * Tìm nhân viên theo trạng thái
     */
    @Query("SELECT e FROM Employee e WHERE e.status = :status AND (e.deleted = false OR e.deleted IS NULL)")
    List<Employee> findByStatus(@Param("status") EmployeeStatus status);

    /**
     * Tìm nhân viên theo manager
     */
    @Query("SELECT e FROM Employee e WHERE e.managerId = :managerId AND (e.deleted = false OR e.deleted IS NULL)")
    List<Employee> findByManagerId(@Param("managerId") Long managerId);

    /**
     * Tìm nhân viên theo user ID
     */
    @Query("SELECT e FROM Employee e WHERE e.userId = :userId AND (e.deleted = false OR e.deleted IS NULL)")
    Optional<Employee> findByUserId(@Param("userId") Long userId);

    /**
     * Tìm kiếm nhân viên theo tên
     */
    @Query("SELECT e FROM Employee e WHERE " +
           "(LOWER(e.firstName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(e.lastName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(e.employeeCode) LIKE LOWER(CONCAT('%', :keyword, '%'))) AND " +
           "(e.deleted = false OR e.deleted IS NULL)")
    Page<Employee> searchEmployees(@Param("keyword") String keyword, Pageable pageable);

    /**
     * Tìm tất cả nhân viên không bị xóa
     */
    @Query("SELECT e FROM Employee e WHERE e.deleted = false OR e.deleted IS NULL")
    Page<Employee> findAllActive(Pageable pageable);

    /**
     * Đếm số nhân viên theo phòng ban
     */
    @Query("SELECT COUNT(e) FROM Employee e WHERE e.departmentId = :departmentId AND (e.deleted = false OR e.deleted IS NULL)")
    Long countByDepartmentId(@Param("departmentId") Long departmentId);

    /**
     * Tìm nhân viên theo khoảng thời gian tuyển dụng
     */
    @Query("SELECT e FROM Employee e WHERE e.hireDate BETWEEN :startDate AND :endDate AND (e.deleted = false OR e.deleted IS NULL)")
    List<Employee> findByHireDateBetween(@Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);
}

