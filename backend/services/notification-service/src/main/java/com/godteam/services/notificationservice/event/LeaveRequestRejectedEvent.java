package com.godteam.services.notificationservice.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Event received when a leave request is rejected
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LeaveRequestRejectedEvent {
    private Long leaveRequestId;
    private Long employeeId;
    private Long approverId;
    private String employeeName;
    private String employeeEmail;
    private LocalDate startDate;
    private LocalDate endDate;
    private String leaveType;
    private String rejectionReason;
}


