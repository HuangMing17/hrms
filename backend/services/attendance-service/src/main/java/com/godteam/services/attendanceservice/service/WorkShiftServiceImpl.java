package com.godteam.services.attendanceservice.service;

import com.godteam.services.attendanceservice.dto.response.WorkShiftResponse;
import com.godteam.services.attendanceservice.entity.WorkShift;
import com.godteam.services.attendanceservice.exception.WorkShiftNotFoundException;
import com.godteam.services.attendanceservice.repository.WorkShiftRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Service implementation cho WorkShift Management
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorkShiftServiceImpl implements WorkShiftService {

    private final WorkShiftRepository workShiftRepository;

    @Override
    @Transactional(readOnly = true)
    public List<WorkShiftResponse> getAllActiveWorkShifts() {
        return workShiftRepository.findActiveWorkShifts().stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public WorkShiftResponse getWorkShiftById(Long id) {
        WorkShift workShift = workShiftRepository.findById(id)
                .orElseThrow(() -> new WorkShiftNotFoundException("WorkShift not found with id: " + id));
        
        if (workShift.isDeleted()) {
            throw new WorkShiftNotFoundException("WorkShift has been deleted");
        }
        
        return mapToResponse(workShift);
    }

    @Override
    @Transactional(readOnly = true)
    public WorkShiftResponse getWorkShiftByName(String name) {
        WorkShift workShift = workShiftRepository.findByName(name)
                .orElseThrow(() -> new WorkShiftNotFoundException("WorkShift not found with name: " + name));
        
        if (workShift.isDeleted()) {
            throw new WorkShiftNotFoundException("WorkShift has been deleted");
        }
        
        return mapToResponse(workShift);
    }

    /**
     * Map WorkShift entity to WorkShiftResponse
     */
    private WorkShiftResponse mapToResponse(WorkShift workShift) {
        return WorkShiftResponse.builder()
                .id(workShift.getId())
                .name(workShift.getName())
                .startTime(workShift.getStartTime())
                .endTime(workShift.getEndTime())
                .breakDuration(workShift.getBreakDuration())
                .active(workShift.getActive())
                .createdAt(workShift.getCreatedAt())
                .updatedAt(workShift.getUpdatedAt())
                .build();
    }
}

