package com.godteam.services.employeeservice.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Event published when an employee is updated
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmployeeUpdatedEvent {
    private Long employeeId;
    private String employeeCode;
    private String fullName;
    private String email;
    private Long departmentId;
    private String departmentName;
    private Long positionId;
    private String positionName;
    private Long updatedBy; // User ID who updated the employee
    private String changeDescription; // Description of what changed
}

