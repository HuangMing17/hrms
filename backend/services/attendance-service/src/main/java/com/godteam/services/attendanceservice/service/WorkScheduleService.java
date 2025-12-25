package com.godteam.services.attendanceservice.service;

import com.godteam.services.attendanceservice.dto.request.CreateWorkScheduleRequest;
import com.godteam.services.attendanceservice.dto.request.UpdateWorkScheduleRequest;
import com.godteam.services.attendanceservice.dto.response.WorkScheduleResponse;
import org.springframework.data.domain.Page;

import java.time.LocalDate;
import java.util.List;

public interface WorkScheduleService {

    WorkScheduleResponse createSchedule(CreateWorkScheduleRequest request);

    WorkScheduleResponse updateSchedule(Long id, UpdateWorkScheduleRequest request);

    void deleteSchedule(Long id);

    Page<WorkScheduleResponse> getSchedules(LocalDate startDate,
                                            LocalDate endDate,
                                            Long departmentId,
                                            Long employeeId,
                                            int page,
                                            int size);

    List<WorkScheduleResponse> getEmployeeSchedules(Long employeeId, Integer month, Integer year);
}

