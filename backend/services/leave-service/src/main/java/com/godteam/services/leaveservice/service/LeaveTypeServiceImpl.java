package com.godteam.services.leaveservice.service;

import com.godteam.services.leaveservice.dto.response.LeaveTypeResponse;
import com.godteam.services.leaveservice.entity.LeaveType;
import com.godteam.services.leaveservice.exception.LeaveTypeNotFoundException;
import com.godteam.services.leaveservice.repository.LeaveTypeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Service implementation cho Leave Type Management
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LeaveTypeServiceImpl implements LeaveTypeService {

    private final LeaveTypeRepository leaveTypeRepository;

    @Override
    @Transactional(readOnly = true)
    public List<LeaveTypeResponse> getAllActiveLeaveTypes() {
        return leaveTypeRepository.findActiveLeaveTypes().stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public LeaveTypeResponse getLeaveTypeById(Long id) {
        LeaveType leaveType = leaveTypeRepository.findById(id)
                .orElseThrow(() -> new LeaveTypeNotFoundException("Leave type not found with id: " + id));

        if (leaveType.isDeleted()) {
            throw new LeaveTypeNotFoundException("Leave type has been deleted");
        }

        return mapToResponse(leaveType);
    }

    @Override
    @Transactional(readOnly = true)
    public LeaveTypeResponse getLeaveTypeByCode(String code) {
        LeaveType leaveType = leaveTypeRepository.findByCode(code)
                .orElseThrow(() -> new LeaveTypeNotFoundException("Leave type not found with code: " + code));

        if (leaveType.isDeleted()) {
            throw new LeaveTypeNotFoundException("Leave type has been deleted");
        }

        return mapToResponse(leaveType);
    }

    /**
     * Map LeaveType entity to LeaveTypeResponse
     */
    private LeaveTypeResponse mapToResponse(LeaveType leaveType) {
        return LeaveTypeResponse.builder()
                .id(leaveType.getId())
                .name(leaveType.getName())
                .code(leaveType.getCode())
                .description(leaveType.getDescription())
                .maxDaysPerYear(leaveType.getMaxDaysPerYear())
                .requiresApproval(leaveType.getRequiresApproval())
                .isPaid(leaveType.getIsPaid())
                .carryForward(leaveType.getCarryForward())
                .active(leaveType.getActive())
                .createdAt(leaveType.getCreatedAt())
                .updatedAt(leaveType.getUpdatedAt())
                .build();
    }
}

