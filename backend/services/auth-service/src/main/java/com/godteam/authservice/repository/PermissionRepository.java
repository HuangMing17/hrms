package com.godteam.authservice.repository;

import com.godteam.authservice.entity.Permission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Repository cho Permission entity
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Repository
public interface PermissionRepository extends JpaRepository<Permission, Long> {

    /**
     * Tìm permission theo tên
     */
    Optional<Permission> findByName(String name);

    /**
     * Kiểm tra permission name đã tồn tại chưa
     */
    boolean existsByName(String name);

    /**
     * Tìm tất cả permission đang active
     */
    List<Permission> findByIsActiveTrue();

    /**
     * Tìm permission theo danh sách tên
     */
    List<Permission> findByNameIn(Set<String> names);

    /**
     * Tìm permission theo resource
     */
    List<Permission> findByResource(String resource);

    /**
     * Tìm permission theo resource và action
     */
    Optional<Permission> findByResourceAndAction(String resource, String action);

    /**
     * Tìm tất cả permission của một role
     */
    @Query("SELECT p FROM Permission p JOIN p.roles r WHERE r.id = :roleId")
    List<Permission> findByRoleId(@Param("roleId") Long roleId);

    /**
     * Tìm tất cả permission của một user (qua roles)
     */
    @Query("SELECT DISTINCT p FROM Permission p JOIN p.roles r JOIN r.users u WHERE u.id = :userId")
    List<Permission> findByUserId(@Param("userId") Long userId);
}

