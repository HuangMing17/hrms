package com.godteam.services.payrollservice.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Event published when a payslip email needs to be sent
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PayslipEmailRequestedEvent {
    private Long payrollId;
    private Long employeeId;
    private String employeeName;
    private String employeeEmail;
    private String employeeCode;
    private Integer payPeriodMonth;
    private Integer payPeriodYear;
    private BigDecimal totalSalary;
    private Long sentBy; // User ID who requested the email (null if auto-send)
    private String customSubject;
    private String customMessage;
}
