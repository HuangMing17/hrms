package com.godteam.services.attendanceservice.service;

import com.godteam.services.attendanceservice.config.AttendanceConfig;
import com.godteam.services.attendanceservice.dto.request.CheckInRequest;
import com.godteam.services.attendanceservice.dto.request.CheckOutRequest;
import com.godteam.services.attendanceservice.dto.request.CreateManualAttendanceRequest;
import com.godteam.services.attendanceservice.dto.response.AttendanceResponse;
import com.godteam.services.attendanceservice.dto.response.AttendanceSummaryResponse;
import com.godteam.services.attendanceservice.dto.response.WorkShiftResponse;
import com.godteam.services.attendanceservice.entity.Attendance;
import com.godteam.services.attendanceservice.enums.AttendanceStatus;
import com.godteam.services.attendanceservice.exception.AlreadyCheckedInException;
import com.godteam.services.attendanceservice.exception.AlreadyCheckedOutException;
import com.godteam.services.attendanceservice.exception.AttendanceNotFoundException;
import com.godteam.services.attendanceservice.client.EmployeeServiceClient;
import com.godteam.services.attendanceservice.repository.AttendanceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Service implementation cho Attendance Management
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AttendanceServiceImpl implements AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final EmployeeServiceClient employeeServiceClient;
    private final WorkShiftService workShiftService;
    private final AttendanceConfig attendanceConfig;
    private static final Duration STANDARD_WORK_HOURS = Duration.ofHours(8);

    @Override
    @Transactional
    public AttendanceResponse checkIn(Long employeeId, CheckInRequest request) {
        log.info("Processing check-in for employee: {}", employeeId);
        
        LocalDate today = LocalDate.now();
        LocalTime checkInTime = LocalTime.now();
        
        // Kiểm tra đã check-in chưa
        if (hasCheckedInToday(employeeId, today)) {
            throw new AlreadyCheckedInException("Employee already checked in today");
        }
        
        // Tạo hoặc cập nhật attendance record
        Attendance attendance = attendanceRepository
                .findByEmployeeIdAndAttendanceDate(employeeId, today)
                .orElse(Attendance.builder()
                        .employeeId(employeeId)
                        .attendanceDate(today)
                        .status(AttendanceStatus.PRESENT)
                        .build());
        
        // 1. Tự động lấy workShiftId từ Employee nếu chưa có
        if (attendance.getWorkShiftId() == null) {
            Long workShiftId = getWorkShiftIdFromEmployee(employeeId);
            if (workShiftId != null) {
                attendance.setWorkShiftId(workShiftId);
                log.debug("Auto-assigned workShiftId {} from employee profile", workShiftId);
            }
        }
        
        // 2. Xác định status dựa trên thời gian check-in và work shift
        AttendanceStatus status = determineCheckInStatus(checkInTime, attendance.getWorkShiftId());
        
        attendance.setCheckInTime(checkInTime);
        attendance.setStatus(status);
        
        if (request.getNotes() != null) {
            attendance.setNotes(request.getNotes());
        }
        
        attendance = attendanceRepository.save(attendance);
        log.info("Check-in successful for employee: {} at {} with status: {}", employeeId, checkInTime, status);
        
        return mapToResponse(attendance);
    }

    @Override
    @Transactional
    public AttendanceResponse checkOut(Long employeeId, CheckOutRequest request) {
        log.info("Processing check-out for employee: {}", employeeId);
        
        LocalDate today = LocalDate.now();
        LocalTime checkOutTime = LocalTime.now();
        
        // Tìm bản ghi chấm công trong ngày
        Attendance attendance = attendanceRepository
                .findByEmployeeIdAndAttendanceDate(employeeId, today)
                .orElseThrow(() -> new AttendanceNotFoundException("No check-in record found for today"));
        
        // Kiểm tra đã check-in chưa
        if (attendance.getCheckInTime() == null) {
            throw new AttendanceNotFoundException("Employee has not checked in today");
        }
        
        // Kiểm tra đã check-out chưa
        if (attendance.getCheckOutTime() != null) {
            throw new AlreadyCheckedOutException("Employee already checked out today");
        }
        
        // Set check-out time
        attendance.setCheckOutTime(checkOutTime);
        
        // Tính toán số giờ làm việc
        Duration workDuration = Duration.between(attendance.getCheckInTime(), checkOutTime);
        attendance.setWorkHours(workDuration);
        
        // Xác định status dựa trên check-out time và work shift
        AttendanceStatus checkOutStatus = determineCheckOutStatus(
                checkOutTime, 
                attendance.getWorkShiftId(),
                attendance.getStatus() // Giữ nguyên status check-in (LATE nếu có)
        );
        
        // Tính toán overtime nếu có
        if (workDuration.compareTo(STANDARD_WORK_HOURS) > 0) {
            Duration overtime = workDuration.minus(STANDARD_WORK_HOURS);
            attendance.setOvertimeHours(overtime);
            // Nếu có overtime và không có vấn đề khác → OVERTIME
            if (checkOutStatus == AttendanceStatus.PRESENT || checkOutStatus == AttendanceStatus.LATE) {
                attendance.setStatus(AttendanceStatus.OVERTIME);
            } else {
                attendance.setStatus(checkOutStatus); // Giữ EARLY_DEPARTURE nếu có
            }
        } else {
            attendance.setStatus(checkOutStatus);
        }
        
        // Cập nhật notes nếu có
        if (request.getNotes() != null && !request.getNotes().trim().isEmpty()) {
            attendance.setNotes(request.getNotes());
        }
        
        attendance = attendanceRepository.save(attendance);
        log.info("Check-out successful for employee: {} at {} with status: {}", employeeId, checkOutTime, attendance.getStatus());
        
        return mapToResponse(attendance);
    }

    @Override
    @Transactional
    public AttendanceResponse createManualAttendance(CreateManualAttendanceRequest request) {
        log.info("Creating manual attendance for employee: {}", request.getEmployeeId());
        
        // Kiểm tra đã có record chưa
        Attendance existing = attendanceRepository
                .findByEmployeeIdAndAttendanceDate(request.getEmployeeId(), request.getAttendanceDate())
                .orElse(null);
        
        if (existing != null && !existing.isDeleted()) {
            throw new RuntimeException("Attendance record already exists for this date");
        }
        
        // Tự động tính status dựa trên thời gian check-in và check-out
        AttendanceStatus calculatedStatus = request.getStatus(); // Mặc định lấy từ request nếu có
        
        // Nếu không có status từ request hoặc có cả check-in và check-out → tự động tính
        if (calculatedStatus == null && request.getCheckInTime() != null && request.getCheckOutTime() != null) {
            // Xác định status check-in
            AttendanceStatus checkInStatus = determineCheckInStatus(request.getCheckInTime(), request.getWorkShiftId());
            
            // Xác định status check-out
            AttendanceStatus checkOutStatus = determineCheckOutStatus(
                    request.getCheckOutTime(),
                    request.getWorkShiftId(),
                    checkInStatus
            );
            
            // Tính toán work duration
            Duration workDuration = Duration.between(request.getCheckInTime(), request.getCheckOutTime());
            
            // Nếu có overtime và không có vấn đề khác → OVERTIME
            if (workDuration.compareTo(STANDARD_WORK_HOURS) > 0) {
                if (checkOutStatus == AttendanceStatus.PRESENT || checkOutStatus == AttendanceStatus.LATE) {
                    calculatedStatus = AttendanceStatus.OVERTIME;
                } else {
                    calculatedStatus = checkOutStatus; // Giữ EARLY_DEPARTURE nếu có
                }
            } else {
                calculatedStatus = checkOutStatus;
            }
            
            // Kiểm tra làm nửa ngày (nếu làm việc < 4 giờ)
            if (workDuration.toHours() < 4 && calculatedStatus != AttendanceStatus.EARLY_DEPARTURE) {
                calculatedStatus = AttendanceStatus.HALF_DAY;
            }
        } else if (calculatedStatus == null) {
            // Nếu không có check-in hoặc check-out và không có status → mặc định là ABSENT
            calculatedStatus = AttendanceStatus.ABSENT;
        }
        
        Attendance attendance = Attendance.builder()
                .employeeId(request.getEmployeeId())
                .attendanceDate(request.getAttendanceDate())
                .checkInTime(request.getCheckInTime())
                .checkOutTime(request.getCheckOutTime())
                .status(calculatedStatus)
                .notes(request.getNotes())
                .workShiftId(request.getWorkShiftId())
                .build();
        
        // Tính work hours và overtime nếu có check-in và check-out
        if (attendance.getCheckInTime() != null && attendance.getCheckOutTime() != null) {
            Duration workDuration = Duration.between(attendance.getCheckInTime(), attendance.getCheckOutTime());
            attendance.setWorkHours(workDuration);
            
            if (workDuration.compareTo(STANDARD_WORK_HOURS) > 0) {
                attendance.setOvertimeHours(workDuration.minus(STANDARD_WORK_HOURS));
            }
        }
        
        attendance = attendanceRepository.save(attendance);
        log.info("Manual attendance created successfully for employee: {}", request.getEmployeeId());
        
        return mapToResponse(attendance);
    }

    @Override
    @Transactional(readOnly = true)
    public AttendanceResponse getAttendanceById(Long id) {
        Attendance attendance = attendanceRepository.findById(id)
                .orElseThrow(() -> new AttendanceNotFoundException("Attendance not found with id: " + id));
        
        if (attendance.isDeleted()) {
            throw new AttendanceNotFoundException("Attendance has been deleted");
        }
        
        return mapToResponse(attendance);
    }

    @Override
    @Transactional(readOnly = true)
    public AttendanceResponse getTodayAttendance(Long employeeId, LocalDate date) {
        Attendance attendance = attendanceRepository
                .findByEmployeeIdAndAttendanceDate(employeeId, date)
                .orElseThrow(() -> new AttendanceNotFoundException("No attendance record found for this date"));
        
        if (attendance.isDeleted()) {
            throw new AttendanceNotFoundException("Attendance has been deleted");
        }
        
        return mapToResponse(attendance);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AttendanceResponse> getEmployeeAttendanceHistory(Long employeeId, LocalDate startDate, 
                                                                 LocalDate endDate, Pageable pageable) {
        Page<Attendance> attendances = attendanceRepository.searchAttendance(
                employeeId, null, startDate, endDate, pageable);
        
        // Batch load employee info và work shifts để tránh N+1 problem
        Map<Long, Map<String, String>> employeeInfoMap = batchLoadEmployeeInfo(attendances.getContent());
        Map<Long, WorkShiftResponse> workShiftMap = batchLoadWorkShifts(attendances.getContent());
        
        return attendances.map(attendance -> mapToResponse(attendance, employeeInfoMap, workShiftMap));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AttendanceResponse> getAttendanceReport(Long departmentId, LocalDate startDate,
                                                        LocalDate endDate, Pageable pageable) {
        // Lấy tất cả attendance trong khoảng thời gian (không filter theo department ở DB level)
        // Vì attendance table không có departmentId, cần filter sau khi load employee info
        Page<Attendance> attendances = attendanceRepository.searchAttendance(
                null, null, startDate, endDate, pageable);
        
        // Batch load employee info và work shifts để tránh N+1 problem
        Map<Long, Map<String, String>> employeeInfoMap = batchLoadEmployeeInfo(attendances.getContent());
        Map<Long, WorkShiftResponse> workShiftMap = batchLoadWorkShifts(attendances.getContent());
        
        // Filter theo departmentId nếu có
        if (departmentId != null) {
            List<Attendance> filteredContent = attendances.getContent().stream()
                    .filter(attendance -> {
                        Map<String, String> employeeInfo = employeeInfoMap.get(attendance.getEmployeeId());
                        if (employeeInfo != null && employeeInfo.containsKey("departmentId")) {
                            String empDeptIdStr = employeeInfo.get("departmentId");
                            if (empDeptIdStr != null && !empDeptIdStr.isEmpty()) {
                                try {
                                    Long empDeptId = Long.parseLong(empDeptIdStr);
                                    return empDeptId.equals(departmentId);
                                } catch (NumberFormatException e) {
                                    log.warn("Invalid departmentId format for employee {}: {}", 
                                            attendance.getEmployeeId(), empDeptIdStr);
                                }
                            }
                        }
                        return false; // Không có departmentId hoặc không khớp → loại bỏ
                    })
                    .collect(Collectors.toList());
            
            // Tạo Page mới với filtered content
            // Note: Total count và pagination sẽ không chính xác nếu filter sau khi query
            // Nhưng đây là cách đơn giản nhất mà không cần thay đổi database schema
            Page<Attendance> filteredPage = new org.springframework.data.domain.PageImpl<>(
                    filteredContent,
                    pageable,
                    filteredContent.size() // Tạm thời dùng size của filtered list
            );
            
            log.debug("Filtered attendance report: {} records from {} total records for departmentId: {}", 
                    filteredContent.size(), attendances.getContent().size(), departmentId);
            
            return filteredPage.map(attendance -> mapToResponse(attendance, employeeInfoMap, workShiftMap));
        }
        
        // Không filter theo department → trả về tất cả
        return attendances.map(attendance -> mapToResponse(attendance, employeeInfoMap, workShiftMap));
    }

    @Override
    @Transactional(readOnly = true)
    public AttendanceSummaryResponse getEmployeeAttendanceSummary(Long employeeId, int month, int year) {
        List<Attendance> attendances = attendanceRepository.findByEmployeeIdAndMonth(employeeId, year, month);
        
        int presentDays = 0;
        int lateDays = 0;
        int absentDays = 0;
        int halfDays = 0;
        long totalWorkMinutes = 0;
        long totalOvertimeMinutes = 0;
        
        for (Attendance att : attendances) {
            if (att.getStatus() == AttendanceStatus.PRESENT || att.getStatus() == AttendanceStatus.OVERTIME) {
                presentDays++;
            } else if (att.getStatus() == AttendanceStatus.LATE) {
                lateDays++;
            } else if (att.getStatus() == AttendanceStatus.ABSENT) {
                absentDays++;
            } else if (att.getStatus() == AttendanceStatus.HALF_DAY) {
                halfDays++;
            }
            
            if (att.getWorkHours() != null) {
                totalWorkMinutes += att.getWorkHours().toMinutes();
            }
            if (att.getOvertimeHours() != null) {
                totalOvertimeMinutes += att.getOvertimeHours().toMinutes();
            }
        }
        
        return AttendanceSummaryResponse.builder()
                .employeeId(employeeId)
                .year(year)
                .month(month)
                .totalDays(attendances.size())
                .presentDays(presentDays)
                .lateDays(lateDays)
                .absentDays(absentDays)
                .halfDays(halfDays)
                .totalWorkHours(totalWorkMinutes)
                .totalOvertimeHours(totalOvertimeMinutes)
                .build();
    }

    @Override
    @Transactional
    public AttendanceResponse updateAttendance(Long id, CreateManualAttendanceRequest request) {
        log.info("Updating attendance: {}", id);
        
        Attendance attendance = attendanceRepository.findById(id)
                .orElseThrow(() -> new AttendanceNotFoundException("Attendance not found with id: " + id));
        
        if (attendance.isDeleted()) {
            throw new RuntimeException("Cannot update deleted attendance");
        }
        
        if (request.getCheckInTime() != null) {
            attendance.setCheckInTime(request.getCheckInTime());
        }
        if (request.getCheckOutTime() != null) {
            attendance.setCheckOutTime(request.getCheckOutTime());
        }
        if (request.getStatus() != null) {
            attendance.setStatus(request.getStatus());
        }
        if (request.getNotes() != null) {
            attendance.setNotes(request.getNotes());
        }
        if (request.getWorkShiftId() != null) {
            attendance.setWorkShiftId(request.getWorkShiftId());
        }
        
        // Recalculate work hours
        if (attendance.getCheckInTime() != null && attendance.getCheckOutTime() != null) {
            Duration workDuration = Duration.between(attendance.getCheckInTime(), attendance.getCheckOutTime());
            attendance.setWorkHours(workDuration);
            
            if (workDuration.compareTo(STANDARD_WORK_HOURS) > 0) {
                attendance.setOvertimeHours(workDuration.minus(STANDARD_WORK_HOURS));
            } else {
                attendance.setOvertimeHours(null);
            }
        }
        
        attendance = attendanceRepository.save(attendance);
        log.info("Attendance updated successfully: {}", id);
        
        return mapToResponse(attendance);
    }

    @Override
    @Transactional
    public void deleteAttendance(Long id) {
        log.info("Deleting attendance: {}", id);
        
        Attendance attendance = attendanceRepository.findById(id)
                .orElseThrow(() -> new AttendanceNotFoundException("Attendance not found with id: " + id));
        
        if (attendance.isDeleted()) {
            throw new RuntimeException("Attendance already deleted");
        }
        
        attendance.softDelete();
        attendanceRepository.save(attendance);
        
        log.info("Attendance deleted successfully: {}", id);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasCheckedInToday(Long employeeId, LocalDate date) {
        return attendanceRepository.findByEmployeeIdAndAttendanceDate(employeeId, date)
                .map(att -> att.getCheckInTime() != null && !att.isDeleted())
                .orElse(false);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasCheckedOutToday(Long employeeId, LocalDate date) {
        return attendanceRepository.findByEmployeeIdAndAttendanceDate(employeeId, date)
                .map(att -> att.getCheckOutTime() != null && !att.isDeleted())
                .orElse(false);
    }

    /**
     * Lấy workShiftId từ Employee Service
     */
    private Long getWorkShiftIdFromEmployee(Long employeeId) {
        try {
            Map<String, String> employeeInfo = employeeServiceClient.getEmployeeInfo(employeeId);
            if (employeeInfo != null && employeeInfo.containsKey("workShiftId")) {
                String workShiftIdStr = employeeInfo.get("workShiftId");
                if (workShiftIdStr != null && !workShiftIdStr.isEmpty()) {
                    try {
                        return Long.parseLong(workShiftIdStr);
                    } catch (NumberFormatException e) {
                        log.warn("Invalid workShiftId format from employee {}: {}", employeeId, workShiftIdStr);
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Failed to get workShiftId from employee {}: {}", employeeId, e.getMessage());
        }
        return null;
    }

    /**
     * Xác định status khi check-in dựa trên thời gian và work shift
     */
    private AttendanceStatus determineCheckInStatus(LocalTime checkInTime, Long workShiftId) {
        if (workShiftId == null) {
            // Không có work shift → PRESENT
            return AttendanceStatus.PRESENT;
        }

        try {
            WorkShiftResponse workShift = workShiftService.getWorkShiftById(workShiftId);
            if (workShift == null || workShift.getStartTime() == null) {
                return AttendanceStatus.PRESENT;
            }

            LocalTime shiftStartTime = workShift.getStartTime();
            Duration tolerance = Duration.ofMinutes(attendanceConfig.getTolerance().getCheckInLateMinutes());
            Duration maxEarly = Duration.ofMinutes(attendanceConfig.getTolerance().getCheckInEarlyMaxMinutes());

            // Check-in sớm (trước ca)
            if (checkInTime.isBefore(shiftStartTime)) {
                Duration earlyMinutes = Duration.between(checkInTime, shiftStartTime);
                if (earlyMinutes.compareTo(maxEarly) > 0) {
                    // Sớm quá 30 phút - có thể là lỗi hoặc đặc biệt
                    log.warn("Employee checked in {} minutes early (exceeds max {} minutes)", 
                            earlyMinutes.toMinutes(), maxEarly.toMinutes());
                } else {
                    log.debug("Employee checked in {} minutes early (within allowed range)", 
                            earlyMinutes.toMinutes());
                }
                return AttendanceStatus.PRESENT; // Vẫn tính là PRESENT
            }

            // Check-in muộn (sau ca)
            if (checkInTime.isAfter(shiftStartTime)) {
                Duration lateMinutes = Duration.between(shiftStartTime, checkInTime);
                if (lateMinutes.compareTo(tolerance) > 0) {
                    // Muộn > tolerance → LATE
                    log.info("Employee checked in {} minutes late (exceeds tolerance {} minutes) → LATE", 
                            lateMinutes.toMinutes(), tolerance.toMinutes());
                    return AttendanceStatus.LATE;
                } else {
                    // Muộn trong tolerance → vẫn PRESENT
                    log.debug("Employee checked in {} minutes late (within tolerance {} minutes) → PRESENT", 
                            lateMinutes.toMinutes(), tolerance.toMinutes());
                    return AttendanceStatus.PRESENT;
                }
            }

            // Check-in đúng giờ
            return AttendanceStatus.PRESENT;

        } catch (Exception e) {
            log.warn("Error determining check-in status: {}", e.getMessage());
            return AttendanceStatus.PRESENT; // Fallback to PRESENT
        }
    }

    /**
     * Xác định status khi check-out dựa trên thời gian và work shift
     */
    private AttendanceStatus determineCheckOutStatus(LocalTime checkOutTime, Long workShiftId, AttendanceStatus currentStatus) {
        if (workShiftId == null) {
            // Không có work shift → giữ nguyên status hiện tại
            return currentStatus != null ? currentStatus : AttendanceStatus.PRESENT;
        }

        try {
            WorkShiftResponse workShift = workShiftService.getWorkShiftById(workShiftId);
            if (workShift == null || workShift.getEndTime() == null) {
                return currentStatus != null ? currentStatus : AttendanceStatus.PRESENT;
            }

            LocalTime shiftEndTime = workShift.getEndTime();
            Duration tolerance = Duration.ofMinutes(attendanceConfig.getTolerance().getCheckOutEarlyMinutes());

            // Check-out sớm
            if (checkOutTime.isBefore(shiftEndTime)) {
                Duration earlyMinutes = Duration.between(checkOutTime, shiftEndTime);
                if (earlyMinutes.compareTo(tolerance) > 0) {
                    // Về sớm > tolerance → EARLY_DEPARTURE
                    log.info("Employee checked out {} minutes early (exceeds tolerance {} minutes) → EARLY_DEPARTURE", 
                            earlyMinutes.toMinutes(), tolerance.toMinutes());
                    return AttendanceStatus.EARLY_DEPARTURE;
                } else {
                    // Về sớm trong tolerance → giữ nguyên status (có thể là LATE từ check-in)
                    log.debug("Employee checked out {} minutes early (within tolerance {} minutes)", 
                            earlyMinutes.toMinutes(), tolerance.toMinutes());
                    return currentStatus != null ? currentStatus : AttendanceStatus.PRESENT;
                }
            }

            // Check-out đúng giờ hoặc muộn → giữ nguyên status (có thể là LATE hoặc PRESENT)
            return currentStatus != null ? currentStatus : AttendanceStatus.PRESENT;

        } catch (Exception e) {
            log.warn("Error determining check-out status: {}", e.getMessage());
            return currentStatus != null ? currentStatus : AttendanceStatus.PRESENT; // Fallback
        }
    }

    /**
     * Batch load employee info để tránh N+1 problem
     * Chỉ gọi API một lần cho mỗi unique employee ID
     */
    private Map<Long, Map<String, String>> batchLoadEmployeeInfo(List<Attendance> attendances) {
        Set<Long> employeeIds = attendances.stream()
                .map(Attendance::getEmployeeId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        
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
     * Batch load work shifts để tránh N+1 problem
     * Chỉ gọi service một lần cho mỗi unique work shift ID
     */
    private Map<Long, WorkShiftResponse> batchLoadWorkShifts(List<Attendance> attendances) {
        Set<Long> workShiftIds = attendances.stream()
                .map(Attendance::getWorkShiftId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        
        Map<Long, WorkShiftResponse> workShiftMap = new HashMap<>();
        for (Long workShiftId : workShiftIds) {
            try {
                WorkShiftResponse workShift = workShiftService.getWorkShiftById(workShiftId);
                if (workShift != null) {
                    workShiftMap.put(workShiftId, workShift);
                }
            } catch (Exception e) {
                log.warn("Failed to fetch work shift info for workShiftId {}: {}", workShiftId, e.getMessage());
            }
        }
        log.debug("Batch loaded work shift info for {} unique work shifts", workShiftMap.size());
        return workShiftMap;
    }

    /**
     * Map Attendance entity to AttendanceResponse (overloaded với batch-loaded data)
     * Sử dụng Map đã load sẵn để tránh N+1 API calls
     */
    private AttendanceResponse mapToResponse(Attendance attendance,
                                            Map<Long, Map<String, String>> employeeInfoMap,
                                            Map<Long, WorkShiftResponse> workShiftMap) {
        AttendanceResponse.AttendanceResponseBuilder builder = AttendanceResponse.builder()
                .id(attendance.getId())
                .employeeId(attendance.getEmployeeId())
                .attendanceDate(attendance.getAttendanceDate())
                .checkInTime(attendance.getCheckInTime())
                .checkOutTime(attendance.getCheckOutTime())
                .status(attendance.getStatus())
                .workHours(attendance.getWorkHours())
                .overtimeHours(attendance.getOvertimeHours())
                .notes(attendance.getNotes())
                .workShiftId(attendance.getWorkShiftId());

        // Lookup employee info từ Map đã load sẵn
        Map<String, String> employeeInfo = employeeInfoMap.get(attendance.getEmployeeId());
        if (employeeInfo != null) {
            builder.employeeName(employeeInfo.get("employeeName"));
            builder.employeeCode(employeeInfo.get("employeeCode"));
            String positionTitle = employeeInfo.get("positionTitle");
            String departmentName = employeeInfo.get("departmentName");
            if (positionTitle != null && !positionTitle.isEmpty()) {
                builder.positionTitle(positionTitle);
            }
            if (departmentName != null && !departmentName.isEmpty()) {
                builder.departmentName(departmentName);
            }
        }

        // Lookup work shift từ Map đã load sẵn
        WorkShiftResponse workShift = workShiftMap.get(attendance.getWorkShiftId());
        if (workShift != null) {
            builder.workShiftName(workShift.getName());
        }

        return builder.build();
    }

    /**
     * Map Attendance entity to AttendanceResponse
     * Populate employeeName, employeeCode từ Employee Service
     * Populate workShiftName từ Work Shift Service
     * 
     * Note: Method này vẫn được sử dụng cho single record queries (getById, getTodayAttendance)
     * Để tránh overhead của batch loading cho single record
     */
    private AttendanceResponse mapToResponse(Attendance attendance) {
        AttendanceResponse.AttendanceResponseBuilder builder = AttendanceResponse.builder()
                .id(attendance.getId())
                .employeeId(attendance.getEmployeeId())
                .attendanceDate(attendance.getAttendanceDate())
                .checkInTime(attendance.getCheckInTime())
                .checkOutTime(attendance.getCheckOutTime())
                .status(attendance.getStatus())
                .workHours(attendance.getWorkHours())
                .overtimeHours(attendance.getOvertimeHours())
                .notes(attendance.getNotes())
                .workShiftId(attendance.getWorkShiftId());

        // Fetch employee info từ Employee Service
        try {
            Map<String, String> employeeInfo = employeeServiceClient.getEmployeeInfo(attendance.getEmployeeId());
            if (employeeInfo != null) {
                builder.employeeName(employeeInfo.get("employeeName"));
                builder.employeeCode(employeeInfo.get("employeeCode"));
                String positionTitle = employeeInfo.get("positionTitle");
                String departmentName = employeeInfo.get("departmentName");
                if (positionTitle != null && !positionTitle.isEmpty()) {
                    builder.positionTitle(positionTitle);
                }
                if (departmentName != null && !departmentName.isEmpty()) {
                    builder.departmentName(departmentName);
                }
            }
        } catch (Exception e) {
            log.warn("Failed to fetch employee info for employeeId {}: {}", 
                    attendance.getEmployeeId(), e.getMessage());
        }

        // Fetch work shift name từ Work Shift Service
        if (attendance.getWorkShiftId() != null) {
            try {
                var workShift = workShiftService.getWorkShiftById(attendance.getWorkShiftId());
                if (workShift != null) {
                    builder.workShiftName(workShift.getName());
                }
            } catch (Exception e) {
                log.warn("Failed to fetch work shift info for workShiftId {}: {}", 
                        attendance.getWorkShiftId(), e.getMessage());
            }
        }

        return builder.build();
    }
}

