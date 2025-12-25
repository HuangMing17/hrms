package com.godteam.services.leaveservice.scheduler;

import com.godteam.services.leaveservice.client.EmployeeServiceClient;
import com.godteam.services.leaveservice.entity.LeaveRequest;
import com.godteam.services.leaveservice.enums.LeaveStatus;
import com.godteam.services.leaveservice.repository.LeaveRequestRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

/**
 * Scheduler tự động đánh dấu các đơn nghỉ phép đã hết hạn
 * và đồng bộ trạng thái nhân viên về ACTIVE khi cần.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LeaveStatusSyncScheduler {

    private final LeaveRequestRepository leaveRequestRepository;
    private final EmployeeServiceClient employeeServiceClient;

    @Value("${leave.status-sync.enabled:true}")
    private boolean statusSyncEnabled;

    /**
     * Chạy hằng ngày lúc 2:00 sáng (có thể override bằng cấu hình)
     */
    @Scheduled(cron = "${leave.status-sync.cron:0 0 2 * * *}")
    public void completeExpiredLeaves() {
        if (!statusSyncEnabled) {
            return;
        }

        LocalDate today = LocalDate.now();
        List<LeaveRequest> expiredLeaves = leaveRequestRepository
                .findByStatusAndEndDateBefore(LeaveStatus.APPROVED, today);

        if (expiredLeaves.isEmpty()) {
            return;
        }

        log.info("Found {} approved leave requests that ended before {}. Marking as COMPLETED.", expiredLeaves.size(), today);

        expiredLeaves.forEach(leaveRequest -> {
            leaveRequest.setStatus(LeaveStatus.COMPLETED);
            leaveRequestRepository.save(leaveRequest);
            syncEmployeeStatusAfterCompletion(leaveRequest.getEmployeeId(), today, leaveRequest.getId());
        });
    }

    private void syncEmployeeStatusAfterCompletion(Long employeeId, LocalDate today, Long leaveRequestId) {
        boolean hasOtherActiveLeave = leaveRequestRepository
                .existsByEmployeeIdAndStatusAndEndDateGreaterThanEqual(employeeId, LeaveStatus.APPROVED, today);

        if (hasOtherActiveLeave) {
            log.info("Employee {} still has active approved leaves. Skipping status revert (leaveRequestId={}).",
                    employeeId, leaveRequestId);
            return;
        }

        boolean updated = employeeServiceClient.updateEmployeeStatus(
                employeeId,
                "ACTIVE",
                "Leave period completed on " + today);

        if (updated) {
            log.info("Employee {} status reverted to ACTIVE after leave completion (leaveRequestId={})",
                    employeeId, leaveRequestId);
        } else {
            log.warn("Failed to update employee {} status after leave completion (leaveRequestId={})",
                    employeeId, leaveRequestId);
        }
    }
}

