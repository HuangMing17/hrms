package com.godteam.services.notificationservice.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Event received when a leave request is created
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LeaveRequestCreatedEvent {
    private Long leaveRequestId;
    private Long employeeId;
    private String employeeName;
    private String employeeEmail;
    private LocalDate startDate;
    private LocalDate endDate;
    private String leaveType;
    private Integer totalDays;
    private String reason;
}


