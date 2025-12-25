package com.godteam.services.attendanceservice.service;

import com.godteam.services.attendanceservice.client.EmployeeServiceClient;
import com.godteam.services.attendanceservice.dto.request.CreateWorkScheduleRequest;
import com.godteam.services.attendanceservice.dto.request.UpdateWorkScheduleRequest;
import com.godteam.services.attendanceservice.dto.response.WorkScheduleResponse;
import com.godteam.services.attendanceservice.dto.response.WorkShiftResponse;
import com.godteam.services.attendanceservice.entity.WorkSchedule;
import com.godteam.services.attendanceservice.enums.WorkScheduleStatus;
import com.godteam.services.attendanceservice.exception.WorkScheduleNotFoundException;
import com.godteam.services.attendanceservice.repository.WorkScheduleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class WorkScheduleServiceImpl implements WorkScheduleService {

    private final WorkScheduleRepository workScheduleRepository;
    private final WorkShiftService workShiftService;
    private final EmployeeServiceClient employeeServiceClient;

    @Override
    @Transactional
    public WorkScheduleResponse createSchedule(CreateWorkScheduleRequest request) {
        validateUniqueSchedule(request.getEmployeeId(), request.getScheduleDate());

        WorkShiftResponse shift = workShiftService.getWorkShiftById(request.getWorkShiftId());
        Map<String, String> employeeInfo = employeeServiceClient.getEmployeeInfo(request.getEmployeeId());

        WorkSchedule workSchedule = WorkSchedule.builder()
                .employeeId(request.getEmployeeId())
                .employeeCode(employeeInfo != null ? employeeInfo.get("employeeCode") : null)
                .employeeName(employeeInfo != null ? employeeInfo.get("employeeName") : null)
                .departmentId(parseLong(employeeInfo != null ? employeeInfo.get("departmentId") : null))
                .departmentName(employeeInfo != null ? employeeInfo.get("departmentName") : null)
                .workShiftId(request.getWorkShiftId())
                .workShiftName(shift != null ? shift.getName() : null)
                .scheduleDate(request.getScheduleDate())
                .status(request.getStatus() != null ? request.getStatus() : WorkScheduleStatus.SCHEDULED)
                .notes(request.getNotes())
                .build();

        WorkSchedule saved = workScheduleRepository.save(workSchedule);
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public WorkScheduleResponse updateSchedule(Long id, UpdateWorkScheduleRequest request) {
        WorkSchedule workSchedule = workScheduleRepository.findById(id)
                .orElseThrow(() -> new WorkScheduleNotFoundException("Work schedule not found with id: " + id));

        if (request.getScheduleDate() != null && !request.getScheduleDate().equals(workSchedule.getScheduleDate())) {
            validateUniqueSchedule(workSchedule.getEmployeeId(), request.getScheduleDate());
            workSchedule.setScheduleDate(request.getScheduleDate());
        }

        if (request.getWorkShiftId() != null && !request.getWorkShiftId().equals(workSchedule.getWorkShiftId())) {
            WorkShiftResponse shift = workShiftService.getWorkShiftById(request.getWorkShiftId());
            workSchedule.setWorkShiftId(request.getWorkShiftId());
            workSchedule.setWorkShiftName(shift != null ? shift.getName() : null);
        }

        if (request.getStatus() != null) {
            workSchedule.setStatus(request.getStatus());
        }

        if (request.getNotes() != null) {
            workSchedule.setNotes(request.getNotes());
        }

        WorkSchedule saved = workScheduleRepository.save(workSchedule);
        return mapToResponse(saved);
    }

    @Override
    @Transactional
    public void deleteSchedule(Long id) {
        WorkSchedule workSchedule = workScheduleRepository.findById(id)
                .orElseThrow(() -> new WorkScheduleNotFoundException("Work schedule not found with id: " + id));
        workSchedule.softDelete();
        workScheduleRepository.save(workSchedule);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<WorkScheduleResponse> getSchedules(LocalDate startDate,
                                                   LocalDate endDate,
                                                   Long departmentId,
                                                   Long employeeId,
                                                   int page,
                                                   int size) {
        LocalDate effectiveStart = startDate != null ? startDate : LocalDate.now().minusWeeks(1);
        LocalDate effectiveEnd = endDate != null ? endDate : LocalDate.now().plusWeeks(1);

        if (effectiveEnd.isBefore(effectiveStart)) {
            throw new IllegalArgumentException("End date must be after start date");
        }

        Pageable pageable = PageRequest.of(page, size);
        Page<WorkSchedule> schedules = workScheduleRepository.findSchedules(employeeId, departmentId,
                effectiveStart, effectiveEnd, pageable);

        List<WorkScheduleResponse> data = schedules.getContent()
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());

        return new PageImpl<>(data, pageable, schedules.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public List<WorkScheduleResponse> getEmployeeSchedules(Long employeeId, Integer month, Integer year) {
        if (employeeId == null) {
            return Collections.emptyList();
        }

        YearMonth yearMonth = determineYearMonth(month, year);
        LocalDate start = yearMonth.atDay(1);
        LocalDate end = yearMonth.atEndOfMonth();

        return workScheduleRepository
                .findByDeletedFalseAndEmployeeIdAndScheduleDateBetween(employeeId, start, end)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    private void validateUniqueSchedule(Long employeeId, LocalDate scheduleDate) {
        if (employeeId == null || scheduleDate == null) {
            return;
        }
        boolean exists = workScheduleRepository.existsByEmployeeIdAndScheduleDateAndDeletedFalse(employeeId, scheduleDate);
        if (exists) {
            throw new IllegalArgumentException(
                    String.format("Employee %s already has a schedule on %s", employeeId, scheduleDate));
        }
    }

    private WorkScheduleResponse mapToResponse(WorkSchedule workSchedule) {
        return WorkScheduleResponse.builder()
                .id(workSchedule.getId())
                .employeeId(workSchedule.getEmployeeId())
                .employeeCode(workSchedule.getEmployeeCode())
                .employeeName(workSchedule.getEmployeeName())
                .departmentId(workSchedule.getDepartmentId())
                .departmentName(workSchedule.getDepartmentName())
                .workShiftId(workSchedule.getWorkShiftId())
                .workShiftName(workSchedule.getWorkShiftName())
                .scheduleDate(workSchedule.getScheduleDate())
                .status(workSchedule.getStatus())
                .notes(workSchedule.getNotes())
                .createdAt(workSchedule.getCreatedAt())
                .updatedAt(workSchedule.getUpdatedAt())
                .build();
    }

    private YearMonth determineYearMonth(Integer month, Integer year) {
        LocalDate now = LocalDate.now();
        int resolvedMonth = month != null ? month : now.getMonthValue();
        int resolvedYear = year != null ? year : now.getYear();
        return YearMonth.of(resolvedYear, resolvedMonth);
    }

    /**
     * Batch load employee info để tránh N+1 problem (nếu cần refresh thông tin employee)
     * Chỉ gọi API một lần cho mỗi unique employee ID
     * 
     * Note: WorkSchedule entity đã denormalize employeeName, employeeCode, departmentName vào DB,
     * nên method này chỉ cần thiết nếu muốn refresh thông tin employee real-time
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

    private Long parseLong(String value) {
        if (value == null) {
            return null;
        }
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}

