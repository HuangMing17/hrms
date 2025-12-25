package com.godteam.services.employeeservice.repository;

import com.godteam.services.employeeservice.entity.EmployeeDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repository cho EmployeeDocument entity
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Repository
public interface EmployeeDocumentRepository extends JpaRepository<EmployeeDocument, Long> {

    /**
     * Tìm tất cả documents của một nhân viên
     */
    List<EmployeeDocument> findByEmployeeId(Long employeeId);

    /**
     * Tìm documents theo loại
     */
    @Query("SELECT d FROM EmployeeDocument d WHERE d.employee.id = :employeeId AND d.documentType = :documentType")
    List<EmployeeDocument> findByEmployeeIdAndDocumentType(
            @Param("employeeId") Long employeeId,
            @Param("documentType") String documentType
    );

    /**
     * Xóa tất cả documents của một nhân viên
     */
    void deleteByEmployeeId(Long employeeId);
}

