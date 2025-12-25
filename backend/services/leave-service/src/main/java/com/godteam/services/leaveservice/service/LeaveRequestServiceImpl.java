package com.godteam.services.leaveservice.service;

import com.godteam.services.leaveservice.dto.request.ApproveLeaveRequest;
import com.godteam.services.leaveservice.dto.request.CreateLeaveRequest;
import com.godteam.services.leaveservice.dto.response.LeaveBalanceResponse;
import com.godteam.services.leaveservice.dto.response.LeaveRequestResponse;
import com.godteam.services.leaveservice.entity.LeaveBalance;
import com.godteam.services.leaveservice.entity.LeaveRequest;
import com.godteam.services.leaveservice.entity.LeaveType;
import com.godteam.services.leaveservice.enums.LeaveStatus;
import com.godteam.services.leaveservice.exception.LeaveBalanceNotFoundException;
import com.godteam.services.leaveservice.exception.LeaveRequestNotFoundException;
import com.godteam.services.leaveservice.exception.LeaveTypeNotFoundException;
import com.godteam.services.leaveservice.client.EmployeeServiceClient;
import com.godteam.services.leaveservice.event.LeaveRequestApprovedEvent;
import com.godteam.services.leaveservice.event.LeaveRequestCreatedEvent;
import com.godteam.services.leaveservice.event.LeaveRequestRejectedEvent;
import com.godteam.services.leaveservice.repository.LeaveBalanceRepository;
import com.godteam.services.leaveservice.repository.LeaveRequestRepository;
import com.godteam.services.leaveservice.repository.LeaveTypeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Service implementation cho Leave Request Management
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LeaveRequestServiceImpl implements LeaveRequestService {

    private final LeaveRequestRepository leaveRequestRepository;
    private final LeaveTypeRepository leaveTypeRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;
    private final EmployeeServiceClient employeeServiceClient;
    private final EventPublisherService eventPublisherService;

    @Override
    @Transactional
    public LeaveRequestResponse createLeaveRequest(Long employeeId, CreateLeaveRequest request) {
        log.info("Creating leave request for employee: {}", employeeId);

        // Validate dates
        if (request.getStartDate().isAfter(request.getEndDate())) {
            throw new RuntimeException("Start date cannot be after end date");
        }

        if (request.getStartDate().isBefore(LocalDate.now())) {
            throw new RuntimeException("Cannot create leave request for past dates");
        }

        // Check for conflicts
        if (hasConflictingLeave(employeeId, request.getStartDate(), request.getEndDate())) {
            throw new RuntimeException("Conflicting leave request exists for this period");
        }

        // Get leave type
        LeaveType leaveType = leaveTypeRepository.findById(request.getLeaveTypeId())
                .orElseThrow(() -> new LeaveTypeNotFoundException(
                        "Leave type not found with id: " + request.getLeaveTypeId()));

        if (!leaveType.getActive()) {
            throw new RuntimeException("Leave type is not active");
        }

        // Calculate leave days
        int leaveDays = calculateLeaveDays(request.getStartDate(), request.getEndDate());

        // Check leave balance
        int currentYear = LocalDate.now().getYear();
        LeaveBalance leaveBalance = leaveBalanceRepository
                .findByEmployeeIdAndLeaveTypeId(employeeId, request.getLeaveTypeId())
                .orElse(null);

        if (leaveBalance != null && leaveBalance.getRemainingDays() < leaveDays) {
            throw new RuntimeException(
                    "Insufficient leave balance. Remaining: " + leaveBalance.getRemainingDays() + " days");
        }

        // Create leave request
        LeaveRequest leaveRequest = LeaveRequest.builder()
                .employeeId(employeeId)
                .leaveTypeId(request.getLeaveTypeId())
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .totalDays(leaveDays)
                .reason(request.getReason())
                .status(LeaveStatus.PENDING)
                .build();

        leaveRequest = leaveRequestRepository.save(leaveRequest);
        log.info("Leave request created successfully: {}", leaveRequest.getId());

        // Publish event for notification
        try {
            Map<String, String> employeeInfo = employeeServiceClient.getEmployeeFullInfo(employeeId);
            // Reuse leaveType variable already fetched above (line 69)

            LeaveRequestCreatedEvent event = LeaveRequestCreatedEvent.builder()
                    .leaveRequestId(leaveRequest.getId())
                    .employeeId(employeeId)
                    .employeeName(employeeInfo != null ? employeeInfo.get("employeeName") : null)
                    .employeeEmail(employeeInfo != null ? employeeInfo.get("email") : null)
                    .startDate(request.getStartDate())
                    .endDate(request.getEndDate())
                    .leaveType(leaveType != null ? leaveType.getName() : null)
                    .totalDays(leaveDays)
                    .reason(request.getReason())
                    .build();

            eventPublisherService.publishLeaveRequestCreated(event);
        } catch (Exception e) {
            log.warn("Failed to publish LeaveRequestCreatedEvent: {}", e.getMessage());
        }

        return mapToResponse(leaveRequest);
    }

    @Override
    @Transactional
    public LeaveRequestResponse approveLeaveRequest(Long id, Long approverId, ApproveLeaveRequest request) {
        log.info("Approving leave request: {} by approver: {}", id, approverId);

        LeaveRequest leaveRequest = leaveRequestRepository.findById(id)
                .orElseThrow(() -> new LeaveRequestNotFoundException("Leave request not found with id: " + id));

        if (leaveRequest.isDeleted()) {
            throw new RuntimeException("Cannot approve deleted leave request");
        }

        if (leaveRequest.getStatus() != LeaveStatus.PENDING) {
            throw new RuntimeException("Can only approve pending leave requests");
        }

        leaveRequest.setStatus(LeaveStatus.APPROVED);
        leaveRequest.setApproverId(approverId);
        leaveRequest.setApprovedAt(LocalDateTime.now());
        leaveRequest.setApproverComments(request.getComments());

        // Deduct leave balance
        deductLeaveBalance(leaveRequest);

        leaveRequest = leaveRequestRepository.save(leaveRequest);
        log.info("Leave request approved successfully: {}", id);

        updateEmployeeStatus(leaveRequest.getEmployeeId(), "ON_LEAVE",
                String.format("Leave #%d approved (%s to %s)", leaveRequest.getId(),
                        leaveRequest.getStartDate(), leaveRequest.getEndDate()));

        // Publish event for notification and email
        try {
            Map<String, String> employeeInfo = employeeServiceClient.getEmployeeFullInfo(leaveRequest.getEmployeeId());
            LeaveType leaveType = leaveTypeRepository.findById(leaveRequest.getLeaveTypeId()).orElse(null);

            LeaveRequestApprovedEvent event = LeaveRequestApprovedEvent.builder()
                    .leaveRequestId(leaveRequest.getId())
                    .employeeId(leaveRequest.getEmployeeId())
                    .approverId(approverId)
                    .employeeName(employeeInfo != null ? employeeInfo.get("employeeName") : null)
                    .employeeEmail(employeeInfo != null ? employeeInfo.get("email") : null)
                    .startDate(leaveRequest.getStartDate())
                    .endDate(leaveRequest.getEndDate())
                    .leaveType(leaveType != null ? leaveType.getName() : null)
                    .totalDays(leaveRequest.getTotalDays())
                    .approverComments(request.getComments())
                    .build();

            eventPublisherService.publishLeaveRequestApproved(event);
        } catch (Exception e) {
            log.warn("Failed to publish LeaveRequestApprovedEvent: {}", e.getMessage());
        }

        return mapToResponse(leaveRequest);
    }

    @Override
    @Transactional
    public LeaveRequestResponse rejectLeaveRequest(Long id, Long approverId, String reason) {
        log.info("Rejecting leave request: {} by approver: {}", id, approverId);

        LeaveRequest leaveRequest = leaveRequestRepository.findById(id)
                .orElseThrow(() -> new LeaveRequestNotFoundException("Leave request not found with id: " + id));

        if (leaveRequest.isDeleted()) {
            throw new RuntimeException("Cannot reject deleted leave request");
        }

        if (leaveRequest.getStatus() != LeaveStatus.PENDING) {
            throw new RuntimeException("Can only reject pending leave requests");
        }

        leaveRequest.setStatus(LeaveStatus.REJECTED);
        leaveRequest.setApproverId(approverId);
        leaveRequest.setApprovedAt(LocalDateTime.now());
        leaveRequest.setApproverComments(reason);

        leaveRequest = leaveRequestRepository.save(leaveRequest);
        log.info("Leave request rejected successfully: {}", id);

        // Publish event for notification and email
        try {
            Map<String, String> employeeInfo = employeeServiceClient.getEmployeeFullInfo(leaveRequest.getEmployeeId());
            LeaveType leaveType = leaveTypeRepository.findById(leaveRequest.getLeaveTypeId()).orElse(null);

            LeaveRequestRejectedEvent event = LeaveRequestRejectedEvent.builder()
                    .leaveRequestId(leaveRequest.getId())
                    .employeeId(leaveRequest.getEmployeeId())
                    .approverId(approverId)
                    .employeeName(employeeInfo != null ? employeeInfo.get("employeeName") : null)
                    .employeeEmail(employeeInfo != null ? employeeInfo.get("email") : null)
                    .startDate(leaveRequest.getStartDate())
                    .endDate(leaveRequest.getEndDate())
                    .leaveType(leaveType != null ? leaveType.getName() : null)
                    .rejectionReason(reason)
                    .build();

            eventPublisherService.publishLeaveRequestRejected(event);
        } catch (Exception e) {
            log.warn("Failed to publish LeaveRequestRejectedEvent: {}", e.getMessage());
        }

        return mapToResponse(leaveRequest);
    }

    @Override
    @Transactional
    public LeaveRequestResponse cancelLeaveRequest(Long id, Long employeeId) {
        log.info("Cancelling leave request: {} by employee: {}", id, employeeId);

        LeaveRequest leaveRequest = leaveRequestRepository.findById(id)
                .orElseThrow(() -> new LeaveRequestNotFoundException("Leave request not found with id: " + id));

        if (!leaveRequest.getEmployeeId().equals(employeeId)) {
            throw new RuntimeException("Employee can only cancel their own leave requests");
        }

        if (leaveRequest.getStatus() != LeaveStatus.PENDING) {
            throw new RuntimeException("Can only cancel pending leave requests");
        }

        leaveRequest.setStatus(LeaveStatus.CANCELLED);
        leaveRequest = leaveRequestRepository.save(leaveRequest);

        log.info("Leave request cancelled successfully: {}", id);
        return mapToResponse(leaveRequest);
    }

    @Override
    @Transactional(readOnly = true)
    public LeaveRequestResponse getLeaveRequestById(Long id) {
        LeaveRequest leaveRequest = leaveRequestRepository.findById(id)
                .orElseThrow(() -> new LeaveRequestNotFoundException("Leave request not found with id: " + id));

        if (leaveRequest.isDeleted()) {
            throw new RuntimeException("Leave request has been deleted");
        }

        return mapToResponse(leaveRequest);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<LeaveRequestResponse> getEmployeeLeaveRequests(Long employeeId, LeaveStatus status, Pageable pageable) {
        Page<LeaveRequest> leaveRequests = leaveRequestRepository.searchLeaveRequests(
                employeeId, status, null, null, null, pageable);

        // Batch load employee info và approver info để tránh N+1 problem
        Set<Long> employeeIds = leaveRequests.getContent().stream()
                .map(LeaveRequest::getEmployeeId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Set<Long> approverIds = leaveRequests.getContent().stream()
                .map(LeaveRequest::getApproverId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        employeeIds.addAll(approverIds); // Combine để batch load một lần
        
        Map<Long, Map<String, String>> employeeInfoMap = batchLoadEmployeeInfo(employeeIds);

        return leaveRequests.map(lr -> mapToResponse(lr, employeeInfoMap));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<LeaveRequestResponse> getPendingLeaveRequests(Long managerId, Pageable pageable) {
        Page<LeaveRequest> leaveRequests = leaveRequestRepository.searchLeaveRequests(
                null, LeaveStatus.PENDING, null, null, null, pageable);

        // Batch load employee info và approver info để tránh N+1 problem
        Set<Long> employeeIds = leaveRequests.getContent().stream()
                .map(LeaveRequest::getEmployeeId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Set<Long> approverIds = leaveRequests.getContent().stream()
                .map(LeaveRequest::getApproverId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        employeeIds.addAll(approverIds); // Combine để batch load một lần
        
        Map<Long, Map<String, String>> employeeInfoMap = batchLoadEmployeeInfo(employeeIds);

        return leaveRequests.map(lr -> mapToResponse(lr, employeeInfoMap));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<LeaveRequestResponse> getAllLeaveRequests(LeaveStatus status, Pageable pageable) {
        log.info("Getting all leave requests with status: {}", status);
        Page<LeaveRequest> leaveRequests = leaveRequestRepository.searchLeaveRequests(
                null, status, null, null, null, pageable);

        // Batch load employee info và approver info để tránh N+1 problem
        Set<Long> employeeIds = leaveRequests.getContent().stream()
                .map(LeaveRequest::getEmployeeId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Set<Long> approverIds = leaveRequests.getContent().stream()
                .map(LeaveRequest::getApproverId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        employeeIds.addAll(approverIds); // Combine để batch load một lần
        
        Map<Long, Map<String, String>> employeeInfoMap = batchLoadEmployeeInfo(employeeIds);

        return leaveRequests.map(lr -> mapToResponse(lr, employeeInfoMap));
    }

    @Override
    @Transactional(readOnly = true)
    public List<LeaveBalanceResponse> getEmployeeLeaveBalance(Long employeeId, int year) {
        List<LeaveBalance> balances = leaveBalanceRepository.findByEmployeeIdAndYear(employeeId, year);
        
        // Batch load employee info để tránh N+1 problem
        Set<Long> employeeIds = balances.stream()
                .map(LeaveBalance::getEmployeeId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, Map<String, String>> employeeInfoMap = batchLoadEmployeeInfo(employeeIds);
        
        return balances.stream()
                .map(balance -> mapBalanceToResponse(balance, employeeInfoMap))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasConflictingLeave(Long employeeId, LocalDate startDate, LocalDate endDate) {
        List<LeaveRequest> conflicts = leaveRequestRepository.findConflictingLeaveRequests(
                employeeId, startDate, endDate, null);
        return !conflicts.isEmpty();
    }

    @Override
    @Transactional(readOnly = true)
    public int calculateLeaveDays(LocalDate startDate, LocalDate endDate) {
        int days = 0;
        LocalDate current = startDate;

        while (!current.isAfter(endDate)) {
            DayOfWeek dayOfWeek = current.getDayOfWeek();
            // Exclude weekends (Saturday and Sunday)
            if (dayOfWeek != DayOfWeek.SATURDAY && dayOfWeek != DayOfWeek.SUNDAY) {
                days++;
            }
            current = current.plusDays(1);
        }

        return days;
    }

    @Override
    @Transactional
    public LeaveRequestResponse updateLeaveRequest(Long id, CreateLeaveRequest request) {
        log.info("Updating leave request: {}", id);

        LeaveRequest leaveRequest = leaveRequestRepository.findById(id)
                .orElseThrow(() -> new LeaveRequestNotFoundException("Leave request not found with id: " + id));

        if (leaveRequest.isDeleted()) {
            throw new RuntimeException("Cannot update deleted leave request");
        }

        if (leaveRequest.getStatus() != LeaveStatus.PENDING) {
            throw new RuntimeException("Can only update pending leave requests");
        }

        // Validate dates
        if (request.getStartDate().isAfter(request.getEndDate())) {
            throw new RuntimeException("Start date cannot be after end date");
        }

        // Check for conflicts (excluding current request)
        List<LeaveRequest> conflicts = leaveRequestRepository.findConflictingLeaveRequests(
                leaveRequest.getEmployeeId(), request.getStartDate(), request.getEndDate(), id);
        if (!conflicts.isEmpty()) {
            throw new RuntimeException("Conflicting leave request exists for this period");
        }

        // Update fields
        leaveRequest.setLeaveTypeId(request.getLeaveTypeId());
        leaveRequest.setStartDate(request.getStartDate());
        leaveRequest.setEndDate(request.getEndDate());
        leaveRequest.setReason(request.getReason());
        leaveRequest.setTotalDays(calculateLeaveDays(request.getStartDate(), request.getEndDate()));

        leaveRequest = leaveRequestRepository.save(leaveRequest);
        log.info("Leave request updated successfully: {}", id);

        return mapToResponse(leaveRequest);
    }

    @Override
    @Transactional
    public void deleteLeaveRequest(Long id) {
        log.info("Deleting leave request: {}", id);

        LeaveRequest leaveRequest = leaveRequestRepository.findById(id)
                .orElseThrow(() -> new LeaveRequestNotFoundException("Leave request not found with id: " + id));

        if (leaveRequest.isDeleted()) {
            throw new RuntimeException("Leave request already deleted");
        }

        leaveRequest.softDelete();
        leaveRequestRepository.save(leaveRequest);

        log.info("Leave request deleted successfully: {}", id);
    }

    /**
     * Deduct leave balance when request is approved
     */
    private void deductLeaveBalance(LeaveRequest leaveRequest) {
        int currentYear = leaveRequest.getStartDate().getYear();
        LeaveBalance balance = leaveBalanceRepository
                .findByEmployeeIdAndLeaveTypeId(leaveRequest.getEmployeeId(), leaveRequest.getLeaveTypeId())
                .orElse(null);

        if (balance == null) {
            // Create new balance if not exists
            LeaveType leaveType = leaveTypeRepository.findById(leaveRequest.getLeaveTypeId())
                    .orElseThrow(() -> new LeaveTypeNotFoundException("Leave type not found"));

            balance = LeaveBalance.builder()
                    .employeeId(leaveRequest.getEmployeeId())
                    .leaveTypeId(leaveRequest.getLeaveTypeId())
                    .year(currentYear)
                    .totalEntitlement(leaveType.getMaxDaysPerYear() != null ? leaveType.getMaxDaysPerYear() : 0)
                    .usedDays(0)
                    .remainingDays(leaveType.getMaxDaysPerYear() != null ? leaveType.getMaxDaysPerYear() : 0)
                    .build();
        }

        balance.setUsedDays(balance.getUsedDays() + leaveRequest.getTotalDays());
        balance.setRemainingDays(balance.getTotalEntitlement() - balance.getUsedDays());

        leaveBalanceRepository.save(balance);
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
     * Map LeaveRequest entity to LeaveRequestResponse (overloaded với batch-loaded data)
     * Sử dụng Map đã load sẵn để tránh N+1 API calls
     */
    private LeaveRequestResponse mapToResponse(LeaveRequest leaveRequest, Map<Long, Map<String, String>> employeeInfoMap) {
        LeaveType leaveType = leaveTypeRepository.findById(leaveRequest.getLeaveTypeId())
                .orElse(null);

        LeaveRequestResponse.LeaveRequestResponseBuilder builder = LeaveRequestResponse.builder()
                .id(leaveRequest.getId())
                .employeeId(leaveRequest.getEmployeeId())
                .leaveTypeId(leaveRequest.getLeaveTypeId())
                .leaveTypeName(leaveType != null ? leaveType.getName() : null)
                .leaveTypeCode(leaveType != null ? leaveType.getCode() : null)
                .startDate(leaveRequest.getStartDate())
                .endDate(leaveRequest.getEndDate())
                .totalDays(leaveRequest.getTotalDays())
                .reason(leaveRequest.getReason())
                .status(leaveRequest.getStatus())
                .approverId(leaveRequest.getApproverId())
                .approverComments(leaveRequest.getApproverComments())
                .approvedAt(leaveRequest.getApprovedAt())
                .createdAt(leaveRequest.getCreatedAt())
                .updatedAt(leaveRequest.getUpdatedAt());

        // Sử dụng batch-loaded employee info
        Map<String, String> employeeInfo = employeeInfoMap.get(leaveRequest.getEmployeeId());
        if (employeeInfo != null) {
            builder.employeeName(employeeInfo.get("employeeName"));
            builder.employeeCode(employeeInfo.get("employeeCode"));
        }

        // Sử dụng batch-loaded approver info (nếu có approverId)
        if (leaveRequest.getApproverId() != null) {
            Map<String, String> approverInfo = employeeInfoMap.get(leaveRequest.getApproverId());
            if (approverInfo != null) {
                builder.approverName(approverInfo.get("employeeName"));
            }
        }

        return builder.build();
    }

    /**
     * Map LeaveRequest entity to LeaveRequestResponse (single record - không batch load)
     * Để tránh overhead của batch loading cho single record
     */
    private LeaveRequestResponse mapToResponse(LeaveRequest leaveRequest) {
        LeaveType leaveType = leaveTypeRepository.findById(leaveRequest.getLeaveTypeId())
                .orElse(null);

        LeaveRequestResponse.LeaveRequestResponseBuilder builder = LeaveRequestResponse.builder()
                .id(leaveRequest.getId())
                .employeeId(leaveRequest.getEmployeeId())
                .leaveTypeId(leaveRequest.getLeaveTypeId())
                .leaveTypeName(leaveType != null ? leaveType.getName() : null)
                .leaveTypeCode(leaveType != null ? leaveType.getCode() : null)
                .startDate(leaveRequest.getStartDate())
                .endDate(leaveRequest.getEndDate())
                .totalDays(leaveRequest.getTotalDays())
                .reason(leaveRequest.getReason())
                .status(leaveRequest.getStatus())
                .approverId(leaveRequest.getApproverId())
                .approverComments(leaveRequest.getApproverComments())
                .approvedAt(leaveRequest.getApprovedAt())
                .createdAt(leaveRequest.getCreatedAt())
                .updatedAt(leaveRequest.getUpdatedAt());

        // Fetch employee info từ Employee Service (single call)
        try {
            Map<String, String> employeeInfo = employeeServiceClient.getEmployeeInfo(leaveRequest.getEmployeeId());
            if (employeeInfo != null) {
                builder.employeeName(employeeInfo.get("employeeName"));
                builder.employeeCode(employeeInfo.get("employeeCode"));
            }
        } catch (Exception e) {
            log.warn("Failed to fetch employee info for employeeId {}: {}",
                    leaveRequest.getEmployeeId(), e.getMessage());
        }

        // Fetch approver info từ Employee Service (nếu có approverId)
        if (leaveRequest.getApproverId() != null) {
            try {
                Map<String, String> approverInfo = employeeServiceClient.getEmployeeInfo(leaveRequest.getApproverId());
                if (approverInfo != null) {
                    builder.approverName(approverInfo.get("employeeName"));
                }
            } catch (Exception e) {
                log.warn("Failed to fetch approver info for approverId {}: {}",
                        leaveRequest.getApproverId(), e.getMessage());
            }
        }

        return builder.build();
    }

    private void updateEmployeeStatus(Long employeeId, String status, String note) {
        boolean updated = employeeServiceClient.updateEmployeeStatus(employeeId, status, note);
        if (!updated) {
            log.warn("Failed to update employee {} status to {}", employeeId, status);
        }
    }

    /**
     * Map LeaveBalance entity to LeaveBalanceResponse (overloaded với batch-loaded data)
     * Sử dụng Map đã load sẵn để tránh N+1 API calls
     */
    private LeaveBalanceResponse mapBalanceToResponse(LeaveBalance balance, Map<Long, Map<String, String>> employeeInfoMap) {
        LeaveType leaveType = leaveTypeRepository.findById(balance.getLeaveTypeId())
                .orElse(null);

        LeaveBalanceResponse.LeaveBalanceResponseBuilder builder = LeaveBalanceResponse.builder()
                .id(balance.getId())
                .employeeId(balance.getEmployeeId())
                .leaveTypeId(balance.getLeaveTypeId())
                .leaveTypeName(leaveType != null ? leaveType.getName() : null)
                .leaveTypeCode(leaveType != null ? leaveType.getCode() : null)
                .totalEntitlement(balance.getTotalEntitlement())
                .usedDays(balance.getUsedDays())
                .remainingDays(balance.getRemainingDays())
                .carryForwardDays(0) // Database không có field này, set default = 0
                .year(balance.getYear());

        // Sử dụng batch-loaded employee info
        Map<String, String> employeeInfo = employeeInfoMap.get(balance.getEmployeeId());
        if (employeeInfo != null) {
            builder.employeeName(employeeInfo.get("employeeName"));
            builder.employeeCode(employeeInfo.get("employeeCode"));
        }

        return builder.build();
    }

    /**
     * Map LeaveBalance entity to LeaveBalanceResponse (single record - không batch load)
     * Để tránh overhead của batch loading cho single record
     */
    private LeaveBalanceResponse mapBalanceToResponse(LeaveBalance balance) {
        LeaveType leaveType = leaveTypeRepository.findById(balance.getLeaveTypeId())
                .orElse(null);

        LeaveBalanceResponse.LeaveBalanceResponseBuilder builder = LeaveBalanceResponse.builder()
                .id(balance.getId())
                .employeeId(balance.getEmployeeId())
                .leaveTypeId(balance.getLeaveTypeId())
                .leaveTypeName(leaveType != null ? leaveType.getName() : null)
                .leaveTypeCode(leaveType != null ? leaveType.getCode() : null)
                .totalEntitlement(balance.getTotalEntitlement())
                .usedDays(balance.getUsedDays())
                .remainingDays(balance.getRemainingDays())
                .carryForwardDays(0) // Database không có field này, set default = 0
                .year(balance.getYear());

        // Fetch employee info từ Employee Service (single call)
        try {
            Map<String, String> employeeInfo = employeeServiceClient.getEmployeeInfo(balance.getEmployeeId());
            if (employeeInfo != null) {
                builder.employeeName(employeeInfo.get("employeeName"));
                builder.employeeCode(employeeInfo.get("employeeCode"));
            }
        } catch (Exception e) {
            log.warn("Failed to fetch employee info for employeeId {}: {}",
                    balance.getEmployeeId(), e.getMessage());
        }

        return builder.build();
    }
}
