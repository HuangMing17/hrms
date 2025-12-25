package com.godteam.authservice.repository;

import com.godteam.authservice.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Repository cho Role entity
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Repository
public interface RoleRepository extends JpaRepository<Role, Long> {

    /**
     * Tìm role theo tên
     */
    Optional<Role> findByName(String name);

    /**
     * Kiểm tra role name đã tồn tại chưa
     */
    boolean existsByName(String name);

    /**
     * Tìm tất cả role đang active
     */
    List<Role> findByIsActiveTrue();

    /**
     * Tìm role theo danh sách tên
     */
    List<Role> findByNameIn(Set<String> names);

    /**
     * Tìm role có permission cụ thể
     */
    @Query("SELECT r FROM Role r JOIN r.permissions p WHERE p.name = :permissionName")
    List<Role> findByPermissionName(@Param("permissionName") String permissionName);

    /**
     * Đếm số user có role này
     */
    @Query("SELECT COUNT(u) FROM User u JOIN u.roles r WHERE r.id = :roleId")
    long countUsersByRoleId(@Param("roleId") Long roleId);
}

