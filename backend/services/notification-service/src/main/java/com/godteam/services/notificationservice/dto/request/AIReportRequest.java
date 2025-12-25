package com.godteam.services.notificationservice.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class AIReportRequest {

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Filters {
        private String startDate;
        private String endDate;
        private Long departmentId;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AttendanceAggregate {
        private Long employeeId;
        private String employeeName;
        private String employeeCode;
        private Integer presentDays;
        private Integer lateDays;
        private Integer absentDays;
        private Integer totalRecords;
        // Bổ sung để AI không phải tự tính:
        // - Số lần làm nửa ngày (HALF_DAY)
        // - Tổng số giờ tăng ca (đã quy đổi ra giờ, ví dụ làm tròn 2 chữ số)
        private Integer halfDays;
        private Double overtimeHours;
    }

    /**
     * DTO cho một dòng trong bảng chấm công HTML mà AI sẽ render.
     * Tất cả số liệu đã được tính sẵn từ backend, AI chỉ cần hiển thị.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AttendanceTableRow {
        private String employeeCode;
        private String employeeName;
        private String positionTitle;
        private Integer totalDays;        // Tổng cộng (ngày công thực)
        private Integer unpaidLeaveDays;  // Nghỉ không lương (ABSENT)
        private Integer holidayDays;       // Nghỉ lễ
        private Integer paidLeaveDays;     // Nghỉ phép
        private Double overtimeHours;      // Giờ tăng ca (đã quy đổi ra giờ)
        private Integer halfDays;         // Số lần HALF_DAY
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class AttendanceSummary {
        private Long totalRecords;
        private Integer totalEmployees;
        private List<AttendanceAggregate> aggregates;
        // Additional detailed metrics for attendance report
        private Object detailedMetrics;
        private List<Object> workShifts;
        private List<Object> schedules;
    }

    /**
     * Phản ánh cấu trúc PayrollSummaryResponse từ payroll-service,
     * nhưng đánh dấu ignoreUnknown để không lỗi nếu có thêm field mới.
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class PayrollSummary {
        private Integer payPeriodMonth;
        private Integer payPeriodYear;
        private Integer totalEmployees;
        private Double totalBaseSalary;
        private Double totalOvertimePay;
        private Double totalAllowances;
        private Double totalDeductions;
        private Double totalGrossPay;
        private Double totalNetPay;
        // Tránh mapping chi tiết danh sách payrolls để payload nhẹ hơn
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LeaveStatusSummary {
        private String status;
        private Long count;
        private Double totalDays;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LeaveSummary {
        private Long totalRequests;
        private List<LeaveStatusSummary> byStatus;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class WorkScheduleStatusSummary {
        private String status;
        private Long count;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class WorkScheduleSummary {
        private Long totalSchedules;
        private Integer totalEmployees;
        private List<WorkScheduleStatusSummary> byStatus;
    }

    private Filters filters;
    private String generatedAt;
    private String reportType; // "overview", "attendance", "payroll", "leave" (schedule is disabled)
    private AttendanceSummary attendance;
    private PayrollSummary payrollSummary;
    private LeaveSummary leaveSummary;
    private WorkScheduleSummary workScheduleSummary;
    
    // Additional detailed data for specific report types
    // For attendance report
    @JsonIgnoreProperties(ignoreUnknown = true)
    private Object attendanceDetails; // Detailed metrics, work shifts, schedules
    
    /**
     * Bảng chấm công đã được tính sẵn từ backend.
     * AI chỉ cần render bảng HTML từ dữ liệu này, không tự tính toán.
     */
    private List<AttendanceTableRow> attendanceTable;
    
    // For payroll report
    @JsonIgnoreProperties(ignoreUnknown = true)
    private Object payrollDetails; // Preview, detailed metrics, allowances
    
    // For leave report
    @JsonIgnoreProperties(ignoreUnknown = true)
    private Object leaveDetails; // Requests, leave types, detailed metrics
    
    // For schedule report
    @JsonIgnoreProperties(ignoreUnknown = true)
    private Object scheduleDetails; // Schedules, work shifts, detailed metrics
}
