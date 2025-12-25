package com.godteam.services.employeeservice.dto.request;

import com.godteam.services.employeeservice.enums.EmployeeStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * DTO cho request tìm kiếm nhân viên
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmployeeSearchRequest {

    private String keyword; // Tìm kiếm theo tên, email, mã nhân viên

    private Long departmentId;

    private Long positionId;

    private EmployeeStatus status;

    private LocalDate hireDateFrom;

    private LocalDate hireDateTo;

    private Integer page = 0;

    private Integer size = 20;

    private String sortBy = "createdAt";

    private String sortDirection = "DESC";
}

