package com.godteam.services.payrollservice.service;

import com.godteam.services.payrollservice.client.AttendanceServiceClient;
import com.godteam.services.payrollservice.client.EmployeeServiceClient;
import com.godteam.services.payrollservice.dto.email.SendEmailRequest;
import com.godteam.services.payrollservice.dto.email.SendEmailResponse;
import com.godteam.services.payrollservice.dto.request.CalculatePayrollRequest;
import com.godteam.services.payrollservice.dto.response.DeductionDetail;
import com.godteam.services.payrollservice.dto.response.PayrollPreviewResponse;
import com.godteam.services.payrollservice.dto.response.PayrollResponse;
import com.godteam.services.payrollservice.dto.response.PayrollSummaryResponse;
import com.godteam.services.payrollservice.entity.Deduction;
import com.godteam.services.payrollservice.entity.Payroll;
import com.godteam.services.payrollservice.entity.Salary;
import com.godteam.services.payrollservice.enums.PayrollStatus;
import com.godteam.services.payrollservice.exception.PayrollNotFoundException;
import com.godteam.services.payrollservice.exception.SalaryNotFoundException;
import com.godteam.services.payrollservice.repository.PayrollRepository;
import com.godteam.services.payrollservice.repository.SalaryRepository;
import com.godteam.services.payrollservice.repository.EmployeeAllowanceRepository;
import com.godteam.services.payrollservice.repository.DeductionRepository;
import com.godteam.services.payrollservice.entity.EmployeeAllowance;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.godteam.services.payrollservice.event.PayslipEmailRequestedEvent;
import com.godteam.services.payrollservice.service.EventPublisherService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Service implementation cho Payroll Management
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PayrollServiceImpl implements PayrollService {

    private final PayrollRepository payrollRepository;
    private final SalaryRepository salaryRepository;
    private final EmployeeAllowanceRepository employeeAllowanceRepository;
    private final DeductionRepository deductionRepository;
    private final EmployeeServiceClient employeeServiceClient;
    private final AttendanceServiceClient attendanceServiceClient;
    private final EmailService emailService;
    private final EventPublisherService eventPublisherService;

    @Override
    @Transactional
    public List<PayrollResponse> calculatePayroll(CalculatePayrollRequest request) {
        log.info("Calculating payroll for period: {}/{}", request.getPayPeriodMonth(), request.getPayPeriodYear());

        List<PayrollResponse> payrollResponses = new ArrayList<>();

        // Note: In a real implementation, we would fetch employees from
        // employee-service
        // For now, we'll create payrolls for provided employee IDs
        if (request.getEmployeeIds() != null && !request.getEmployeeIds().isEmpty()) {
            List<Exception> errors = new ArrayList<>();
            for (Long employeeId : request.getEmployeeIds()) {
                try {
                    PayrollResponse payrollResponse = calculatePayrollForEmployee(employeeId, request);
                    payrollResponses.add(payrollResponse);
                } catch (SalaryNotFoundException e) {
                    log.error("No active salary found for employee {}: {}", employeeId, e.getMessage());
                    errors.add(e);
                    // Continue with next employee instead of failing entire request
                } catch (PayrollNotFoundException e) {
                    log.error("Payroll not found for employee {}: {}", employeeId, e.getMessage());
                    errors.add(e);
                    // Continue with next employee
                } catch (Exception e) {
                    log.error("Error calculating payroll for employee {}: {}", employeeId, e.getMessage(), e);
                    errors.add(e);
                    // Don't throw immediately - collect all errors first
                }
            }

            // If all employees failed, throw exception
            if (payrollResponses.isEmpty() && !errors.isEmpty()) {
                String errorMessage = "Failed to calculate payroll for all employees. First error: "
                        + errors.get(0).getMessage();
                throw new RuntimeException(errorMessage, errors.get(0));
            }
        }

        log.info("Completed calculating payroll for {} employees", payrollResponses.size());
        return payrollResponses;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PayrollPreviewResponse> previewPayroll(int month, int year, Long departmentId) {
        log.info("Previewing payroll (running salary) for period: {}/{}", month, year);

        // Lấy ngày tham chiếu trong tháng cần preview
        LocalDate today = LocalDate.now();
        LocalDate periodStart = LocalDate.of(year, month, 1);
        LocalDate referenceDate;
        if (today.getYear() == year && today.getMonthValue() == month) {
            // Nếu đang ở đúng tháng cần xem → tính tới hôm nay
            referenceDate = today;
        } else {
            // Nếu xem lại tháng khác → lấy ngày cuối tháng đó
            referenceDate = periodStart.withDayOfMonth(periodStart.lengthOfMonth());
        }

        // Tạm thời: lấy tất cả salary đang hiệu lực tại referenceDate
        // (sau này có thể filter thêm theo departmentId bằng cách gọi employee-service)
        List<Salary> activeSalaries = salaryRepository.findActiveSalariesByDate(referenceDate);

        // Batch load employee info để tránh N+1 problem
        // Dùng getEmployeeFullInfo để có departmentId và departmentName
        Set<Long> employeeIds = activeSalaries.stream()
                .map(Salary::getEmployeeId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, Map<String, String>> employeeInfoMap = batchLoadEmployeeFullInfo(employeeIds);

        List<PayrollPreviewResponse> previews = new ArrayList<>();

        for (Salary salary : activeSalaries) {
            try {
                Long employeeId = salary.getEmployeeId();
                if (employeeId == null) {
                    log.warn("Skipping salary with null employeeId: salaryId={}", salary.getId());
                    continue;
                }

                BigDecimal baseSalary = salary.getBaseSalary() != null ? salary.getBaseSalary() : BigDecimal.ZERO;
                BigDecimal totalAllowances = BigDecimal.ZERO;
                BigDecimal totalDeductions = BigDecimal.ZERO;
                BigDecimal overtimePay = BigDecimal.ZERO;
                List<DeductionDetail> deductionDetails = new ArrayList<>();

            // Tính phụ cấp từ employee allowances và phân loại
            List<EmployeeAllowance> employeeAllowances = employeeAllowanceRepository
                    .findActiveAllowancesByEmployeeAndDate(employeeId, referenceDate);
            BigDecimal lunchAllowance = BigDecimal.ZERO;
            BigDecimal phoneAllowance = BigDecimal.ZERO;
            BigDecimal responsibilityAllowance = BigDecimal.ZERO;
            
            for (EmployeeAllowance ea : employeeAllowances) {
                BigDecimal allowanceAmount = ea.getCustomAmount() != null
                        ? ea.getCustomAmount()
                        : ea.getAllowance().getAmount();
                totalAllowances = totalAllowances.add(allowanceAmount);
                
                // Phân loại phụ cấp theo tên (không có type riêng cho từng loại)
                String allowanceName = ea.getAllowance().getName() != null 
                        ? ea.getAllowance().getName().toLowerCase() 
                        : "";
                
                if (allowanceName.contains("ăn") || allowanceName.contains("lunch") || allowanceName.contains("trưa")) {
                    lunchAllowance = lunchAllowance.add(allowanceAmount);
                } else if (allowanceName.contains("điện thoại") || allowanceName.contains("phone") || allowanceName.contains("điện")) {
                    phoneAllowance = phoneAllowance.add(allowanceAmount);
                } else if (allowanceName.contains("trách nhiệm") || allowanceName.contains("responsibility") || allowanceName.contains("trách")) {
                    responsibilityAllowance = responsibilityAllowance.add(allowanceAmount);
                }
            }

            // Tính khấu trừ với chi tiết
            // 1. Thuế TNCN (10% lương cơ bản)
            BigDecimal tax = baseSalary.multiply(BigDecimal.valueOf(0.1));
            if (tax.compareTo(BigDecimal.ZERO) > 0) {
                deductionDetails.add(DeductionDetail.builder()
                        .name("Thuế Thu Nhập Cá Nhân")
                        .description("Thuế TNCN 10% lương cơ bản")
                        .amount(tax)
                        .type("PERCENTAGE")
                        .mandatory(true)
                        .build());
                totalDeductions = totalDeductions.add(tax);
            }

            // 2. Lấy các deductions từ bảng deductions
            List<Deduction> activeDeductions = deductionRepository.findActiveDeductions();
            for (Deduction deduction : activeDeductions) {
                BigDecimal deductionAmount = BigDecimal.ZERO;
                if (deduction.getType().name().equals("FIXED")) {
                    deductionAmount = deduction.getAmount();
                } else if (deduction.getType().name().equals("PERCENTAGE")) {
                    deductionAmount = baseSalary.multiply(deduction.getAmount())
                            .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                }

                if (deductionAmount.compareTo(BigDecimal.ZERO) > 0) {
                    deductionDetails.add(DeductionDetail.builder()
                            .name(deduction.getName())
                            .description(deduction.getDescription() != null ? deduction.getDescription() : "")
                            .amount(deductionAmount)
                            .type(deduction.getType().name())
                            .mandatory(deduction.getMandatory())
                            .build());
                    totalDeductions = totalDeductions.add(deductionAmount);
                }
            }

            // Lấy tổng quan chấm công cho tháng cần preview
            int presentDays = 0;
            int actualWorkingDays = 0;
            try {
                Map<String, Object> summary = attendanceServiceClient
                        .getEmployeeAttendanceSummary(employeeId, month, year);
                if (summary != null) {
                    presentDays = parseInt(summary.get("presentDays"));
                    int lateDays = parseInt(summary.get("lateDays"));
                    int absentDays = parseInt(summary.get("absentDays"));
                    int halfDays = parseInt(summary.get("halfDays"));
                    long totalOvertimeMinutes = parseLong(summary.get("totalOvertimeHours"));
                    
                    // Ngày công thực tế = presentDays + lateDays + (halfDays * 0.5)
                    actualWorkingDays = presentDays + lateDays + (int) Math.round(halfDays * 0.5);
                    
                    log.debug("Preview payroll for employee {}: presentDays={}, lateDays={}, absentDays={}, halfDays={}, actualWorkingDays={}, totalOvertimeMinutes={}",
                            employeeId, presentDays, lateDays, absentDays, halfDays, actualWorkingDays, totalOvertimeMinutes);

                // Phạt đi trễ
                if (lateDays > 0) {
                    BigDecimal latePenalty = BigDecimal.valueOf(lateDays).multiply(BigDecimal.valueOf(50_000));
                    deductionDetails.add(DeductionDetail.builder()
                            .name("Phạt đi trễ")
                            .description("Đi trễ " + lateDays + " lần")
                            .amount(latePenalty)
                            .type("FIXED")
                            .mandatory(false)
                            .build());
                    totalDeductions = totalDeductions.add(latePenalty);
                }

                // Phạt vắng mặt
                if (absentDays > 0) {
                    BigDecimal absencePenalty = BigDecimal.valueOf(absentDays).multiply(BigDecimal.valueOf(100_000));
                    deductionDetails.add(DeductionDetail.builder()
                            .name("Phạt vắng mặt")
                            .description("Vắng mặt " + absentDays + " ngày")
                            .amount(absencePenalty)
                            .type("FIXED")
                            .mandatory(false)
                            .build());
                    totalDeductions = totalDeductions.add(absencePenalty);
                }

                // Tính lương làm thêm giờ (overtime)
                // Công thức: 1 giờ OT = (baseSalary / số-ngày-làm-việc-trong-tháng / 8 giờ) * 1.5
                // totalOvertimeHours từ Attendance Service là số phút, cần chuyển sang giờ
                if (totalOvertimeMinutes > 0) {
                    BigDecimal hours = BigDecimal.valueOf(totalOvertimeMinutes)
                            .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
                    int standardWorkingDays = calculateWorkingDaysInMonth(month, year);
                    BigDecimal dailyRate = baseSalary
                            .divide(BigDecimal.valueOf(standardWorkingDays), 2, RoundingMode.HALF_UP);
                    BigDecimal hourlyRate = dailyRate
                            .divide(BigDecimal.valueOf(8), 2, RoundingMode.HALF_UP);
                    overtimePay = hours.multiply(hourlyRate).multiply(BigDecimal.valueOf(1.5));
                    log.info(
                            "✅ Calculated overtime pay for employee {}: {} hours ({} minutes) = {} VND (baseSalary={}, dailyRate={}, hourlyRate={})",
                            employeeId, hours, totalOvertimeMinutes, overtimePay, baseSalary, dailyRate, hourlyRate);
                } else {
                    log.debug("No overtime for employee {}: totalOvertimeMinutes={}", employeeId, totalOvertimeMinutes);
                }
                } else {
                    log.warn("⚠️  Attendance summary is null for employee {} period {}/{}", employeeId, month, year);
                }
            } catch (Exception e) {
                log.warn("⚠️  Failed to get attendance summary for employee {} period {}/{}: {}", 
                        employeeId, month, year, e.getMessage());
                // Tiếp tục với giá trị mặc định (presentDays=0, actualWorkingDays=0)
            }

            // Tính lương thực tế dựa trên ngày công
            int standardWorkingDays = calculateWorkingDaysInMonth(month, year);
            BigDecimal actualSalary = BigDecimal.ZERO;
            if (actualWorkingDays > 0) {
                actualSalary = baseSalary
                        .multiply(BigDecimal.valueOf(actualWorkingDays))
                        .divide(BigDecimal.valueOf(standardWorkingDays), 2, RoundingMode.HALF_UP);
            } else {
                // Nếu không có ngày công, dùng lương cơ bản
                actualSalary = baseSalary;
            }

            BigDecimal grossPay = actualSalary
                    .add(totalAllowances)
                    .add(overtimePay);
            BigDecimal netPay = grossPay
                    .subtract(totalDeductions);

            PayrollPreviewResponse.PayrollPreviewResponseBuilder builder = PayrollPreviewResponse.builder()
                    .employeeId(employeeId)
                    .payPeriodMonth(month)
                    .payPeriodYear(year)
                    .baseSalary(baseSalary)
                    .totalAllowances(totalAllowances)
                    .totalDeductions(totalDeductions)
                    .overtimePay(overtimePay)
                    .grossPay(grossPay)
                    .netPay(netPay)
                    .deductionDetails(deductionDetails)
                    .actualWorkingDays(actualWorkingDays)
                    .presentDays(presentDays)
                    .actualSalary(actualSalary)
                    .lunchAllowance(lunchAllowance)
                    .phoneAllowance(phoneAllowance)
                    .responsibilityAllowance(responsibilityAllowance);

            // Lấy thêm tên, mã, chức vụ, phòng ban từ batch-loaded map
            Map<String, String> employeeInfo = employeeInfoMap.get(employeeId);
            if (employeeInfo != null && !employeeInfo.isEmpty()) {
                String employeeName = employeeInfo.get("employeeName");
                String employeeCode = employeeInfo.get("employeeCode");
                String positionTitle = employeeInfo.get("positionTitle");
                String departmentName = employeeInfo.get("departmentName");

                // Nếu không có tên hoặc mã nhân viên, có thể employee đã bị xóa
                if (employeeName == null || employeeName.isEmpty() ||
                        employeeCode == null || employeeCode.isEmpty()) {
                    log.debug("Skipping employee in preview (missing name/code): employeeId {}", employeeId);
                    continue; // Bỏ qua employee này
                }

                builder.employeeName(employeeName);
                builder.employeeCode(employeeCode);
                if (positionTitle != null && !positionTitle.isEmpty()) {
                    builder.positionTitle(positionTitle);
                }
                if (departmentName != null && !departmentName.isEmpty()) {
                    builder.departmentName(departmentName);
                }
            } else {
                // Nếu không có trong map, có thể employee đã bị xóa hoặc không tồn tại
                log.debug("Skipping employee in preview (no employee info in batch): employeeId {}", employeeId);
                continue; // Bỏ qua employee này
            }

            previews.add(builder.build());
            } catch (Exception e) {
                log.error("Error generating preview for employee {}: {}", 
                        salary.getEmployeeId(), e.getMessage(), e);
                // Tiếp tục với employee tiếp theo thay vì dừng toàn bộ
            }
        }

        // Filter theo departmentId nếu có
        if (departmentId != null) {
            int beforeFilter = previews.size();
            previews = previews.stream()
                .filter(p -> {
                    Map<String, String> info = employeeInfoMap.get(p.getEmployeeId());
                    if (info != null && info.containsKey("departmentId")) {
                        String deptIdStr = info.get("departmentId");
                        if (deptIdStr != null && !deptIdStr.isEmpty()) {
                            try {
                                Long empDeptId = Long.parseLong(deptIdStr);
                                return empDeptId.equals(departmentId);
                            } catch (NumberFormatException e) {
                                log.warn("Invalid departmentId format for employee {}: {}", 
                                    p.getEmployeeId(), deptIdStr);
                                return false;
                            }
                        }
                    }
                    // Nếu không có departmentId trong info, bỏ qua employee này
                    log.debug("Employee {} has no departmentId in info map, filtering out", p.getEmployeeId());
                    return false;
                })
                .collect(Collectors.toList());
            log.info("Filtered from {} to {} preview rows for departmentId {}", beforeFilter, previews.size(), departmentId);
        }

        log.info("Generated {} payroll preview rows for period {}/{}", previews.size(), month, year);
        if (previews.isEmpty()) {
            log.warn("⚠️  No payroll preview data generated. Check if employees have active salaries and employee info is available.");
        }
        return previews;
    }

    /**
     * Calculate payroll for a single employee
     */
    private PayrollResponse calculatePayrollForEmployee(Long employeeId, CalculatePayrollRequest request) {
        // Check if payroll already exists
        if (payrollExists(employeeId, request.getPayPeriodMonth(), request.getPayPeriodYear())) {
            Payroll existing = payrollRepository
                    .findByEmployeeIdAndPayPeriodMonthAndPayPeriodYear(
                            employeeId, request.getPayPeriodMonth(), request.getPayPeriodYear())
                    .orElseThrow(() -> new PayrollNotFoundException("Payroll not found"));

            // Recalculate if needed
            return mapToResponse(existing);
        }

        // Get current salary
        Salary salary = salaryRepository.findCurrentSalaryByEmployee(employeeId)
                .orElseThrow(() -> new SalaryNotFoundException("No active salary found for employee: " + employeeId));

        // Calculate base salary (monthly)
        BigDecimal baseSalary = salary.getBaseSalary();

        // Calculate allowances from employee_allowances table
        BigDecimal totalAllowances = BigDecimal.ZERO;
        if (request.getIncludeAllowances()) {
            // Lấy ngày tham chiếu (ngày cuối tháng của pay period)
            LocalDate payPeriodStart = LocalDate.of(request.getPayPeriodYear(), request.getPayPeriodMonth(), 1);
            LocalDate referenceDate = payPeriodStart.withDayOfMonth(payPeriodStart.lengthOfMonth());

            // Tính phụ cấp từ employee allowances
            List<EmployeeAllowance> employeeAllowances = employeeAllowanceRepository
                    .findActiveAllowancesByEmployeeAndDate(employeeId, referenceDate);
            for (EmployeeAllowance ea : employeeAllowances) {
                BigDecimal allowanceAmount = ea.getCustomAmount() != null
                        ? ea.getCustomAmount()
                        : ea.getAllowance().getAmount();
                totalAllowances = totalAllowances.add(allowanceAmount);
            }
        }

        // Calculate deductions với chi tiết từng khoản
        BigDecimal totalDeductions = BigDecimal.ZERO;
        List<DeductionDetail> deductionDetails = new ArrayList<>();

        if (request.getIncludeDeductions()) {
            // 1. Thuế TNCN (10% lương cơ bản)
            BigDecimal tax = baseSalary.multiply(BigDecimal.valueOf(0.1));
            if (tax.compareTo(BigDecimal.ZERO) > 0) {
                deductionDetails.add(DeductionDetail.builder()
                        .name("Thuế Thu Nhập Cá Nhân")
                        .description("Thuế TNCN 10% lương cơ bản")
                        .amount(tax)
                        .type("PERCENTAGE")
                        .mandatory(true)
                        .build());
                totalDeductions = totalDeductions.add(tax);
            }

            // 2. Lấy các deductions từ bảng deductions (nếu có)
            List<Deduction> activeDeductions = deductionRepository.findActiveDeductions();
            for (Deduction deduction : activeDeductions) {
                BigDecimal deductionAmount = BigDecimal.ZERO;
                if (deduction.getType().name().equals("FIXED")) {
                    deductionAmount = deduction.getAmount();
                } else if (deduction.getType().name().equals("PERCENTAGE")) {
                    // Tính theo phần trăm lương cơ bản
                    deductionAmount = baseSalary.multiply(deduction.getAmount())
                            .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
                }

                if (deductionAmount.compareTo(BigDecimal.ZERO) > 0) {
                    deductionDetails.add(DeductionDetail.builder()
                            .name(deduction.getName())
                            .description(deduction.getDescription() != null ? deduction.getDescription() : "")
                            .amount(deductionAmount)
                            .type(deduction.getType().name())
                            .mandatory(deduction.getMandatory())
                            .build());
                    totalDeductions = totalDeductions.add(deductionAmount);
                }
            }
        }

        // Tính phạt đi trễ / vắng mặt và tăng ca dựa trên Attendance Service
        BigDecimal overtimePay = BigDecimal.ZERO;
        if (request.getIncludeOvertime() || request.getIncludeDeductions()) {
            Map<String, Object> summary = attendanceServiceClient
                    .getEmployeeAttendanceSummary(employeeId, request.getPayPeriodMonth(), request.getPayPeriodYear());
            if (summary != null) {
                int lateDays = parseInt(summary.get("lateDays"));
                int absentDays = parseInt(summary.get("absentDays"));
                long totalOvertimeMinutes = parseLong(summary.get("totalOvertimeHours"));
                log.debug(
                        "Calculate payroll for employee {}: lateDays={}, absentDays={}, totalOvertimeMinutes={}, includeOvertime={}",
                        employeeId, lateDays, absentDays, totalOvertimeMinutes, request.getIncludeOvertime());

                // Phạt: đi trễ 50k / lần, nghỉ không lương 100k / ngày
                if (lateDays > 0) {
                    BigDecimal latePenalty = BigDecimal.valueOf(lateDays).multiply(BigDecimal.valueOf(50_000));
                    deductionDetails.add(DeductionDetail.builder()
                            .name("Phạt đi trễ")
                            .description("Đi trễ " + lateDays + " lần")
                            .amount(latePenalty)
                            .type("FIXED")
                            .mandatory(false)
                            .build());
                    totalDeductions = totalDeductions.add(latePenalty);
                }

                if (absentDays > 0) {
                    BigDecimal absencePenalty = BigDecimal.valueOf(absentDays).multiply(BigDecimal.valueOf(100_000));
                    deductionDetails.add(DeductionDetail.builder()
                            .name("Phạt vắng mặt")
                            .description("Vắng mặt " + absentDays + " ngày")
                            .amount(absencePenalty)
                            .type("FIXED")
                            .mandatory(false)
                            .build());
                    totalDeductions = totalDeductions.add(absencePenalty);
                }

                // Tính lương làm thêm giờ (overtime)
                // Công thức: 1 giờ OT = (baseSalary / số-ngày-làm-việc-trong-tháng / 8 giờ) * 1.5
                // totalOvertimeHours từ Attendance Service là số phút, cần chuyển sang giờ
                // Chỉ tính nếu request.getIncludeOvertime() = true
                if (request.getIncludeOvertime() && totalOvertimeMinutes > 0) {
                    BigDecimal hours = BigDecimal.valueOf(totalOvertimeMinutes)
                            .divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
                    int standardWorkingDays = calculateWorkingDaysInMonth(
                            request.getPayPeriodMonth(), request.getPayPeriodYear());
                    BigDecimal dailyRate = baseSalary
                            .divide(BigDecimal.valueOf(standardWorkingDays), 2, RoundingMode.HALF_UP);
                    BigDecimal hourlyRate = dailyRate
                            .divide(BigDecimal.valueOf(8), 2, RoundingMode.HALF_UP);
                    overtimePay = hours.multiply(hourlyRate).multiply(BigDecimal.valueOf(1.5));
                    log.info(
                            "✅ Calculated overtime pay for employee {}: {} hours ({} minutes) = {} VND (baseSalary={}, includeOvertime={})",
                            employeeId, hours, totalOvertimeMinutes, overtimePay, baseSalary,
                            request.getIncludeOvertime());
                } else if (totalOvertimeMinutes > 0 && !request.getIncludeOvertime()) {
                    log.warn(
                            "⚠️  Overtime data available for employee {} ({} minutes) but includeOvertime=false, skipping calculation",
                            employeeId, totalOvertimeMinutes);
                } else if (totalOvertimeMinutes == 0) {
                    log.debug("No overtime for employee {}: totalOvertimeMinutes=0", employeeId);
                }
            } else {
                log.warn("⚠️  Attendance summary is null for employee {} period {}/{}",
                        employeeId, request.getPayPeriodMonth(), request.getPayPeriodYear());
            }
        }

        // Calculate pay period dates
        LocalDate payPeriodStart = LocalDate.of(request.getPayPeriodYear(), request.getPayPeriodMonth(), 1);
        LocalDate payPeriodEnd = payPeriodStart.withDayOfMonth(payPeriodStart.lengthOfMonth());
        LocalDate payDate = payPeriodStart.plusMonths(1).withDayOfMonth(1); // Pay on 1st of next month

        // Tổng hợp gross/net pay
        BigDecimal grossPay = baseSalary
                .add(totalAllowances)
                .add(overtimePay);
        BigDecimal netPay = grossPay
                .subtract(totalDeductions);

        // Create payroll
        Payroll payroll = Payroll.builder()
                .employeeId(employeeId)
                .payPeriodMonth(request.getPayPeriodMonth())
                .payPeriodYear(request.getPayPeriodYear())
                .payPeriodStart(payPeriodStart)
                .payPeriodEnd(payPeriodEnd)
                .payDate(payDate)
                .baseSalary(baseSalary)
                .totalAllowances(totalAllowances)
                .totalDeductions(totalDeductions)
                .overtimePay(overtimePay)
                .grossPay(grossPay)
                .netPay(netPay)
                .deductionDetails(deductionDetails)
                .status(PayrollStatus.DRAFT)
                .build();

        payroll = payrollRepository.save(payroll);
        log.info("Payroll saved successfully for employee: {}", employeeId);

        // Flush to ensure payroll is persisted before mapping
        payrollRepository.flush();

        // Map to response - if employee service call fails, it's caught and logged
        // but doesn't cause transaction rollback
        return mapToResponse(payroll);
    }

    @Override
    @Transactional(readOnly = true)
    public PayrollResponse getPayrollById(Long id) {
        Payroll payroll = payrollRepository.findById(id)
                .orElseThrow(() -> new PayrollNotFoundException("Payroll not found with id: " + id));

        if (payroll.isDeleted()) {
            throw new RuntimeException("Payroll has been deleted");
        }

        return mapToResponse(payroll);
    }

    @Override
    @Transactional(readOnly = true)
    public PayrollResponse getEmployeePayroll(Long employeeId, int month, int year) {
        Payroll payroll = payrollRepository
                .findByEmployeeIdAndPayPeriodMonthAndPayPeriodYear(employeeId, month, year)
                .orElseThrow(() -> new PayrollNotFoundException(
                        "Payroll not found for employee: " + employeeId + " period: " + month + "/" + year));

        if (payroll.isDeleted()) {
            throw new RuntimeException("Payroll has been deleted");
        }

        return mapToResponse(payroll);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PayrollResponse> getEmployeePayrollHistory(Long employeeId, LocalDate startDate,
            LocalDate endDate, Pageable pageable) {
        // Note: This is simplified - in real implementation, filter by date range
        Page<Payroll> payrolls = payrollRepository.searchPayrolls(
                employeeId, null, null, null, pageable);

        // Batch load employee info để tránh N+1 problem
        Map<Long, Map<String, String>> employeeInfoMap = batchLoadEmployeeInfo(
                payrolls.getContent().stream()
                        .map(Payroll::getEmployeeId)
                        .filter(Objects::nonNull)
                        .collect(Collectors.toSet()));

        return payrolls.map(payroll -> mapToResponse(payroll, employeeInfoMap));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PayrollResponse> getDepartmentPayrollReport(Long departmentId, int month, int year, Pageable pageable) {
        // Lấy payrolls theo tháng/năm (chưa filter phòng ban)
        Page<Payroll> payrollPage = payrollRepository.searchPayrolls(
                null, null, month, year, pageable);

        List<Payroll> payrolls = new ArrayList<>(payrollPage.getContent());

        // Batch load employee full info để có departmentId / positionTitle
        Map<Long, Map<String, String>> employeeInfoMap = batchLoadEmployeeFullInfo(
                payrolls.stream()
                        .map(Payroll::getEmployeeId)
                        .filter(Objects::nonNull)
                        .collect(Collectors.toSet()));

        // Filter theo departmentId nếu có
        if (departmentId != null) {
            int beforeFilter = payrolls.size();
            payrolls = payrolls.stream()
                    .filter(p -> {
                        Map<String, String> info = employeeInfoMap.get(p.getEmployeeId());
                        if (info != null && info.containsKey("departmentId")) {
                            String deptIdStr = info.get("departmentId");
                            if (deptIdStr != null && !deptIdStr.isEmpty()) {
                                try {
                                    Long empDeptId = Long.parseLong(deptIdStr);
                                    return empDeptId.equals(departmentId);
                                } catch (NumberFormatException e) {
                                    log.warn("Invalid departmentId format for employee {}: {}",
                                            p.getEmployeeId(), deptIdStr);
                                    return false;
                                }
                            }
                        }
                        // Nếu không có departmentId trong info, bỏ qua employee này
                        log.debug("Employee {} has no departmentId in info map, filtering out", p.getEmployeeId());
                        return false;
                    })
                    .collect(Collectors.toList());
            log.info("Filtered department payrolls from {} to {} rows for departmentId {}",
                    beforeFilter, payrolls.size(), departmentId);
        }

        // Map sang PayrollResponse, enrich thêm employeeName/Code/position/departmentName
        List<PayrollResponse> responses = payrolls.stream()
                .map(p -> mapToResponse(p, employeeInfoMap))
                .collect(Collectors.toList());

        // Trả về PageImpl với thông tin phân trang dựa trên pageable hiện tại
        return new PageImpl<>(responses, pageable, responses.size());
    }

    @Override
    @Transactional(readOnly = true)
    public PayrollSummaryResponse getPayrollSummary(int month, int year, Long departmentId) {
        List<Payroll> payrolls = payrollRepository.findByPayPeriodMonthAndPayPeriodYear(month, year);

        // Nếu không có payrolls thật, tự động fallback sang preview
        if (payrolls == null || payrolls.isEmpty()) {
            log.info("No actual payrolls found for {}/{}, falling back to preview", month, year);
            List<PayrollPreviewResponse> previews = previewPayroll(month, year, departmentId);

            // Convert previews to PayrollResponse và tính tổng
            BigDecimal totalBaseSalary = BigDecimal.ZERO;
            BigDecimal totalOvertimePay = BigDecimal.ZERO;
            BigDecimal totalAllowances = BigDecimal.ZERO;
            BigDecimal totalDeductions = BigDecimal.ZERO;
            BigDecimal totalGrossPay = BigDecimal.ZERO;
            BigDecimal totalNetPay = BigDecimal.ZERO;

            List<PayrollResponse> payrollResponses = new ArrayList<>();
            for (int i = 0; i < previews.size(); i++) {
                PayrollPreviewResponse preview = previews.get(i);
                totalBaseSalary = totalBaseSalary.add(preview.getBaseSalary() != null ? preview.getBaseSalary() : BigDecimal.ZERO);
                totalOvertimePay = totalOvertimePay.add(preview.getOvertimePay() != null ? preview.getOvertimePay() : BigDecimal.ZERO);
                totalAllowances = totalAllowances.add(preview.getTotalAllowances() != null ? preview.getTotalAllowances() : BigDecimal.ZERO);
                totalDeductions = totalDeductions.add(preview.getTotalDeductions() != null ? preview.getTotalDeductions() : BigDecimal.ZERO);
                totalGrossPay = totalGrossPay.add(preview.getGrossPay() != null ? preview.getGrossPay() : BigDecimal.ZERO);
                totalNetPay = totalNetPay.add(preview.getNetPay() != null ? preview.getNetPay() : BigDecimal.ZERO);

                payrollResponses.add(convertPreviewToResponse(preview, i));
            }

            return PayrollSummaryResponse.builder()
                    .payPeriodMonth(month)
                    .payPeriodYear(year)
                    .totalEmployees(previews.size())
                    .totalBaseSalary(totalBaseSalary)
                    .totalOvertimePay(totalOvertimePay)
                    .totalAllowances(totalAllowances)
                    .totalDeductions(totalDeductions)
                    .totalGrossPay(totalGrossPay)
                    .totalNetPay(totalNetPay)
                    .payrolls(payrollResponses)
                    .isPreview(true) // Đánh dấu đây là preview
                    .build();
        }

        // Logic hiện tại cho payrolls thật
        // Batch load employee info để tránh N+1 problem
        // Dùng batchLoadEmployeeFullInfo để có departmentId cho filter
        Set<Long> employeeIds = payrolls.stream()
                        .map(Payroll::getEmployeeId)
                        .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, Map<String, String>> employeeInfoMap = batchLoadEmployeeFullInfo(employeeIds);

        // Filter theo departmentId nếu có
        if (departmentId != null) {
            int beforeFilter = payrolls.size();
            payrolls = payrolls.stream()
                .filter(p -> {
                    Map<String, String> info = employeeInfoMap.get(p.getEmployeeId());
                    if (info != null && info.containsKey("departmentId")) {
                        String deptIdStr = info.get("departmentId");
                        if (deptIdStr != null && !deptIdStr.isEmpty()) {
                            try {
                                Long empDeptId = Long.parseLong(deptIdStr);
                                return empDeptId.equals(departmentId);
                            } catch (NumberFormatException e) {
                                log.warn("Invalid departmentId format for employee {}: {}", 
                                    p.getEmployeeId(), deptIdStr);
                                return false;
                            }
                        }
                    }
                    // Nếu không có departmentId trong info, bỏ qua employee này
                    log.debug("Employee {} has no departmentId in info map, filtering out", p.getEmployeeId());
                    return false;
                })
                .collect(Collectors.toList());
            log.info("Filtered payrolls from {} to {} rows for departmentId {}", beforeFilter, payrolls.size(), departmentId);
        }

        BigDecimal totalBaseSalary = BigDecimal.ZERO;
        BigDecimal totalOvertimePay = BigDecimal.ZERO;
        BigDecimal totalAllowances = BigDecimal.ZERO;
        BigDecimal totalDeductions = BigDecimal.ZERO;
        BigDecimal totalGrossPay = BigDecimal.ZERO;
        BigDecimal totalNetPay = BigDecimal.ZERO;

        for (Payroll payroll : payrolls) {
            totalBaseSalary = totalBaseSalary.add(payroll.getBaseSalary());
            totalOvertimePay = totalOvertimePay.add(payroll.getOvertimePay());
            totalAllowances = totalAllowances.add(payroll.getTotalAllowances());
            totalDeductions = totalDeductions.add(payroll.getTotalDeductions());
            totalGrossPay = totalGrossPay.add(payroll.getGrossPay());
            totalNetPay = totalNetPay.add(payroll.getNetPay());
        }

        return PayrollSummaryResponse.builder()
                .payPeriodMonth(month)
                .payPeriodYear(year)
                .totalEmployees(payrolls.size())
                .totalBaseSalary(totalBaseSalary)
                .totalOvertimePay(totalOvertimePay)
                .totalAllowances(totalAllowances)
                .totalDeductions(totalDeductions)
                .totalGrossPay(totalGrossPay)
                .totalNetPay(totalNetPay)
                .payrolls(payrolls.stream()
                        .map(payroll -> mapToResponse(payroll, employeeInfoMap))
                        .collect(Collectors.toList()))
                .isPreview(false) // Payrolls thật
                .build();
    }

    @Override
    @Transactional
    public PayrollResponse approvePayroll(Long id, Long approverId) {
        log.info("Approving payroll: {} by approver: {}", id, approverId);

        Payroll payroll = payrollRepository.findById(id)
                .orElseThrow(() -> new PayrollNotFoundException("Payroll not found with id: " + id));

        if (payroll.isDeleted()) {
            throw new RuntimeException("Cannot approve deleted payroll");
        }

        if (payroll.getStatus() != PayrollStatus.DRAFT && payroll.getStatus() != PayrollStatus.PENDING_APPROVAL) {
            throw new RuntimeException("Can only approve draft or pending approval payrolls");
        }

        payroll.setStatus(PayrollStatus.PROCESSED);
        payroll.setProcessedAt(LocalDateTime.now());
        payroll = payrollRepository.save(payroll);

        log.info("Payroll approved successfully: {}", id);
        return mapToResponse(payroll);
    }

    @Override
    @Transactional
    public PayrollResponse completePayroll(Long id) {
        log.info("Completing payroll: {}", id);

        Payroll payroll = payrollRepository.findById(id)
                .orElseThrow(() -> new PayrollNotFoundException("Payroll not found with id: " + id));

        if (payroll.isDeleted()) {
            throw new RuntimeException("Cannot complete deleted payroll");
        }

        if (payroll.getStatus() != PayrollStatus.PROCESSED) {
            throw new RuntimeException("Can only complete processed payrolls");
        }

        payroll.setStatus(PayrollStatus.PAID);
        payroll = payrollRepository.save(payroll);

        log.info("Payroll completed successfully: {}", id);

        // Publish event for email sending (async via RabbitMQ)
        try {
            log.info("Publishing PayslipEmailRequestedEvent for payroll: {}", id);

            // Get employee info for event (use getEmployeeFullInfo to get email)
            Map<String, String> employeeInfo = employeeServiceClient.getEmployeeFullInfo(payroll.getEmployeeId());
            String employeeName = employeeInfo != null ? employeeInfo.get("employeeName") : null;
            String employeeEmail = employeeInfo != null ? employeeInfo.get("email") : null;
            String employeeCode = employeeInfo != null ? employeeInfo.get("employeeCode") : null;

            PayslipEmailRequestedEvent event = PayslipEmailRequestedEvent.builder()
                    .payrollId(id)
                    .employeeId(payroll.getEmployeeId())
                    .employeeName(employeeName)
                    .employeeEmail(employeeEmail)
                    .employeeCode(employeeCode)
                    .payPeriodMonth(payroll.getPayPeriodMonth())
                    .payPeriodYear(payroll.getPayPeriodYear())
                    .totalSalary(payroll.getBaseSalary()
                            .add(payroll.getTotalAllowances() != null ? payroll.getTotalAllowances() : BigDecimal.ZERO)
                            .subtract(payroll.getTotalDeductions() != null ? payroll.getTotalDeductions()
                                    : BigDecimal.ZERO)
                            .add(payroll.getOvertimePay() != null ? payroll.getOvertimePay() : BigDecimal.ZERO))
                    .sentBy(null) // System auto-send
                    .build();

            eventPublisherService.publishPayslipEmailRequested(event);
        } catch (Exception e) {
            // Log error but don't fail the complete operation
            log.error("Error publishing PayslipEmailRequestedEvent for payroll {}: {}", id, e.getMessage(), e);
        }

        return mapToResponse(payroll);
    }

    @Override
    @Transactional
    public PayrollResponse updatePayroll(Long id, CalculatePayrollRequest request) {
        log.info("Updating payroll: {}", id);

        Payroll payroll = payrollRepository.findById(id)
                .orElseThrow(() -> new PayrollNotFoundException("Payroll not found with id: " + id));

        if (payroll.isDeleted()) {
            throw new RuntimeException("Cannot update deleted payroll");
        }

        if (payroll.getStatus() != PayrollStatus.DRAFT) {
            throw new RuntimeException("Can only update draft payrolls");
        }

        // Recalculate if needed
        // For now, just update the status
        payroll = payrollRepository.save(payroll);

        log.info("Payroll updated successfully: {}", id);
        return mapToResponse(payroll);
    }

    @Override
    @Transactional
    public void deletePayroll(Long id) {
        log.info("Deleting payroll: {}", id);

        Payroll payroll = payrollRepository.findById(id)
                .orElseThrow(() -> new PayrollNotFoundException("Payroll not found with id: " + id));

        if (payroll.isDeleted()) {
            throw new RuntimeException("Payroll already deleted");
        }

        payroll.softDelete();
        payrollRepository.save(payroll);

        log.info("Payroll deleted successfully: {}", id);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean payrollExists(Long employeeId, int month, int year) {
        return payrollRepository.findByEmployeeIdAndPayPeriodMonthAndPayPeriodYear(employeeId, month, year)
                .isPresent();
    }

    private int parseInt(Object value) {
        if (value == null)
            return 0;
        try {
            if (value instanceof Number n) {
                return n.intValue();
            }
            return Integer.parseInt(value.toString());
        } catch (NumberFormatException ex) {
            log.warn("Failed to parse int from value {}: {}", value, ex.getMessage());
            return 0;
        }
    }

    private long parseLong(Object value) {
        if (value == null)
            return 0L;
        try {
            if (value instanceof Number n) {
                return n.longValue();
            }
            return Long.parseLong(value.toString());
        } catch (NumberFormatException ex) {
            log.warn("Failed to parse long from value {}: {}", value, ex.getMessage());
            return 0L;
        }
    }

    /**
     * Tính số ngày làm việc trong tháng (loại trừ Thứ 7 và Chủ Nhật).
     */
    private int calculateWorkingDaysInMonth(int month, int year) {
        LocalDate firstDay = LocalDate.of(year, month, 1);
        LocalDate lastDay = firstDay.withDayOfMonth(firstDay.lengthOfMonth());

        int workingDays = 0;
        LocalDate current = firstDay;
        while (!current.isAfter(lastDay)) {
            DayOfWeek dayOfWeek = current.getDayOfWeek();
            if (dayOfWeek != DayOfWeek.SATURDAY && dayOfWeek != DayOfWeek.SUNDAY) {
                workingDays++;
            }
            current = current.plusDays(1);
        }
        return workingDays;
    }

    /**
     * Batch load employee info để tránh N+1 problem
     * Chỉ gọi API một lần cho mỗi unique employee ID
     */
    private Map<Long, Map<String, String>> batchLoadEmployeeInfo(Set<Long> employeeIds) {
        Map<Long, Map<String, String>> employeeInfoMap = new HashMap<>();
        for (Long employeeId : employeeIds) {
            try {
                Map<String, String> info = employeeServiceClient.getEmployeeInfo(employeeId);
                if (info != null) {
                    employeeInfoMap.put(employeeId, info);
                }
            } catch (Exception e) {
                log.warn("Failed to fetch employee info for employeeId {}: {}", employeeId, e.getMessage());
            }
        }
        log.debug("Batch loaded employee info for {} unique employees", employeeInfoMap.size());
        return employeeInfoMap;
    }

    /**
     * Batch load employee full info (bao gồm departmentId, departmentName, positionTitle)
     * để tránh N+1 problem và hỗ trợ filter theo departmentId
     */
    private Map<Long, Map<String, String>> batchLoadEmployeeFullInfo(Set<Long> employeeIds) {
        Map<Long, Map<String, String>> employeeInfoMap = new HashMap<>();
        for (Long employeeId : employeeIds) {
            try {
                Map<String, String> info = employeeServiceClient.getEmployeeFullInfo(employeeId);
                if (info != null) {
                    employeeInfoMap.put(employeeId, info);
                }
            } catch (Exception e) {
                log.warn("Failed to fetch employee full info for employeeId {}: {}", employeeId, e.getMessage());
            }
        }
        log.debug("Batch loaded employee full info for {} unique employees", employeeInfoMap.size());
        return employeeInfoMap;
    }

    /**
     * Map Payroll entity to PayrollResponse (overloaded với batch-loaded data)
     * Sử dụng Map đã load sẵn để tránh N+1 API calls
     */
    private PayrollResponse mapToResponse(Payroll payroll, Map<Long, Map<String, String>> employeeInfoMap) {
        PayrollResponse.PayrollResponseBuilder builder = PayrollResponse.builder()
                .id(payroll.getId())
                .employeeId(payroll.getEmployeeId())
                .payPeriodMonth(payroll.getPayPeriodMonth())
                .payPeriodYear(payroll.getPayPeriodYear())
                .payDate(payroll.getPayDate())
                .baseSalary(payroll.getBaseSalary())
                .totalAllowances(payroll.getTotalAllowances())
                .totalDeductions(payroll.getTotalDeductions())
                .overtimePay(payroll.getOvertimePay())
                .grossPay(payroll.getGrossPay())
                .netPay(payroll.getNetPay())
                .status(payroll.getStatus())
                .payslipPath(payroll.getPayslipPath())
                .processedAt(payroll.getProcessedAt())
                .createdAt(payroll.getCreatedAt())
                .updatedAt(payroll.getUpdatedAt())
                .deductionDetails(
                        payroll.getDeductionDetails() != null ? payroll.getDeductionDetails() : new ArrayList<>());

        // Sử dụng batch-loaded employee info
        Map<String, String> employeeInfo = employeeInfoMap.get(payroll.getEmployeeId());
        if (employeeInfo != null) {
            builder.employeeName(employeeInfo.get("employeeName"));
            builder.employeeCode(employeeInfo.get("employeeCode"));

            // Bổ sung thêm chức vụ và tên phòng ban cho các báo cáo chi tiết
            String positionTitle = employeeInfo.get("positionTitle");
            String departmentName = employeeInfo.get("departmentName");
            if (positionTitle != null && !positionTitle.isEmpty()) {
                builder.positionTitle(positionTitle);
            }
            if (departmentName != null && !departmentName.isEmpty()) {
                builder.departmentName(departmentName);
            }
        }

        // Enrich thêm các field mở rộng (ngày công, lương thực tế, phụ cấp chi tiết)
        enrichPayrollResponseWithComputedFields(payroll, builder);

        return builder.build();
    }

    /**
     * Map Payroll entity to PayrollResponse (single record - không batch load)
     * Để tránh overhead của batch loading cho single record
     */
    private PayrollResponse mapToResponse(Payroll payroll) {
        PayrollResponse.PayrollResponseBuilder builder = PayrollResponse.builder()
                .id(payroll.getId())
                .employeeId(payroll.getEmployeeId())
                .payPeriodMonth(payroll.getPayPeriodMonth())
                .payPeriodYear(payroll.getPayPeriodYear())
                .payDate(payroll.getPayDate())
                .baseSalary(payroll.getBaseSalary())
                .totalAllowances(payroll.getTotalAllowances())
                .totalDeductions(payroll.getTotalDeductions())
                .overtimePay(payroll.getOvertimePay())
                .grossPay(payroll.getGrossPay())
                .netPay(payroll.getNetPay())
                .status(payroll.getStatus())
                .payslipPath(payroll.getPayslipPath())
                .processedAt(payroll.getProcessedAt())
                .createdAt(payroll.getCreatedAt())
                .updatedAt(payroll.getUpdatedAt())
                .deductionDetails(
                        payroll.getDeductionDetails() != null ? payroll.getDeductionDetails() : new ArrayList<>());

        // Fetch employee info từ Employee Service (single call)
        try {
            Map<String, String> employeeInfo = employeeServiceClient.getEmployeeInfo(payroll.getEmployeeId());
            if (employeeInfo != null) {
                builder.employeeName(employeeInfo.get("employeeName"));
                builder.employeeCode(employeeInfo.get("employeeCode"));
            }
        } catch (Exception e) {
            log.warn("Failed to fetch employee info for employeeId {}: {}",
                    payroll.getEmployeeId(), e.getMessage());
        }

        // Enrich thêm các field mở rộng cho các endpoint single-record
        enrichPayrollResponseWithComputedFields(payroll, builder);

        return builder.build();
    }

    /**
     * Enrich PayrollResponse với các field không lưu trực tiếp trong entity Payroll
     * (ngày công thực tế, lương thực tế, phụ cấp chi tiết).
     * Mục tiêu: phục vụ báo cáo/AI mà KHÔNG thay đổi dữ liệu gốc trong DB.
     */
    private void enrichPayrollResponseWithComputedFields(
            Payroll payroll,
            PayrollResponse.PayrollResponseBuilder builder) {
        try {
            Long employeeId = payroll.getEmployeeId();
            if (employeeId == null) {
                return;
            }

            int month = payroll.getPayPeriodMonth();
            int year = payroll.getPayPeriodYear();

            BigDecimal baseSalary = payroll.getBaseSalary() != null ? payroll.getBaseSalary() : BigDecimal.ZERO;

            // 1. Lấy tổng quan chấm công để tính presentDays / actualWorkingDays
            int presentDays = 0;
            int actualWorkingDays = 0;
            try {
                Map<String, Object> summary = attendanceServiceClient
                        .getEmployeeAttendanceSummary(employeeId, month, year);
                if (summary != null) {
                    presentDays = parseInt(summary.get("presentDays"));
                    int lateDays = parseInt(summary.get("lateDays"));
                    int halfDays = parseInt(summary.get("halfDays"));

                    // Ngày công thực tế = presentDays + lateDays + (halfDays * 0.5)
                    actualWorkingDays = presentDays + lateDays + (int) Math.round(halfDays * 0.5);
                }
            } catch (Exception e) {
                log.debug("Failed to enrich attendance info for payroll {}: {}",
                        payroll.getId(), e.getMessage());
            }

            // 2. Tính lương thực tế dựa trên ngày công (nếu có)
            BigDecimal actualSalary = baseSalary;
            if (actualWorkingDays > 0) {
                int standardWorkingDays = calculateWorkingDaysInMonth(month, year);
                try {
                    actualSalary = baseSalary
                            .multiply(BigDecimal.valueOf(actualWorkingDays))
                            .divide(BigDecimal.valueOf(standardWorkingDays), 2, RoundingMode.HALF_UP);
                } catch (Exception e) {
                    log.debug("Failed to compute actualSalary for payroll {}: {}",
                            payroll.getId(), e.getMessage());
                }
            }

            // 3. Phân loại phụ cấp chi tiết (ăn trưa, điện thoại, trách nhiệm)
            BigDecimal lunchAllowance = BigDecimal.ZERO;
            BigDecimal phoneAllowance = BigDecimal.ZERO;
            BigDecimal responsibilityAllowance = BigDecimal.ZERO;
            try {
                LocalDate periodStart = LocalDate.of(year, month, 1);
                LocalDate referenceDate = periodStart.withDayOfMonth(periodStart.lengthOfMonth());

                List<EmployeeAllowance> employeeAllowances = employeeAllowanceRepository
                        .findActiveAllowancesByEmployeeAndDate(employeeId, referenceDate);

                for (EmployeeAllowance ea : employeeAllowances) {
                    BigDecimal allowanceAmount = ea.getCustomAmount() != null
                            ? ea.getCustomAmount()
                            : ea.getAllowance().getAmount();

                    String allowanceName = ea.getAllowance().getName() != null
                            ? ea.getAllowance().getName().toLowerCase()
                            : "";

                    if (allowanceName.contains("ăn") || allowanceName.contains("lunch") || allowanceName.contains("trưa")) {
                        lunchAllowance = lunchAllowance.add(allowanceAmount);
                    } else if (allowanceName.contains("điện thoại") || allowanceName.contains("phone")
                            || allowanceName.contains("điện")) {
                        phoneAllowance = phoneAllowance.add(allowanceAmount);
                    } else if (allowanceName.contains("trách nhiệm") || allowanceName.contains("responsibility")
                            || allowanceName.contains("trách")) {
                        responsibilityAllowance = responsibilityAllowance.add(allowanceAmount);
                    }
                }
            } catch (Exception e) {
                log.debug("Failed to enrich allowance breakdown for payroll {}: {}",
                        payroll.getId(), e.getMessage());
            }

            // 4. Gán vào builder (chỉ là dữ liệu bổ sung, không thay đổi tổng trong DB)
            builder
                    .presentDays(presentDays > 0 ? presentDays : null)
                    .actualWorkingDays(actualWorkingDays > 0 ? actualWorkingDays : null)
                    .actualSalary(actualSalary)
                    .lunchAllowance(lunchAllowance.compareTo(BigDecimal.ZERO) > 0 ? lunchAllowance : null)
                    .phoneAllowance(phoneAllowance.compareTo(BigDecimal.ZERO) > 0 ? phoneAllowance : null)
                    .responsibilityAllowance(
                            responsibilityAllowance.compareTo(BigDecimal.ZERO) > 0 ? responsibilityAllowance : null);
        } catch (Exception e) {
            log.debug("Failed to enrich payroll response (id={}): {}", payroll.getId(), e.getMessage());
        }
    }

    /**
     * Convert PayrollPreviewResponse sang PayrollResponse để dùng trong summary
     * Preview không có ID thật, nên sẽ dùng ID ảo (âm)
     */
    private PayrollResponse convertPreviewToResponse(PayrollPreviewResponse preview, int index) {
        return PayrollResponse.builder()
                .id(-1L * (index + 1)) // ID ảo để frontend phân biệt
                .employeeId(preview.getEmployeeId())
                .employeeName(preview.getEmployeeName())
                .employeeCode(preview.getEmployeeCode())
                .payPeriodMonth(preview.getPayPeriodMonth())
                .payPeriodYear(preview.getPayPeriodYear())
                .payDate(null) // Preview chưa có payDate
                .baseSalary(preview.getBaseSalary())
                .totalAllowances(preview.getTotalAllowances())
                .totalDeductions(preview.getTotalDeductions())
                .overtimePay(preview.getOvertimePay())
                .grossPay(preview.getGrossPay())
                .netPay(preview.getNetPay())
                .status(preview.getStatus() != null ? preview.getStatus() : PayrollStatus.DRAFT)
                .payslipPath(null) // Preview chưa có payslip
                .processedAt(null) // Preview chưa được process
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .deductionDetails(preview.getDeductionDetails() != null 
                    ? preview.getDeductionDetails() 
                    : new ArrayList<>())
                .build();
    }
}
