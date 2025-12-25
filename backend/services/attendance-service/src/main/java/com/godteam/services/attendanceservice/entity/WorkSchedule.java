package com.godteam.services.attendanceservice.entity;

import com.godteam.services.attendanceservice.enums.WorkScheduleStatus;
import jakarta.persistence.*;
import jakarta.persistence.PrePersist;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Entity
@Table(name = "work_schedules",
        uniqueConstraints = @UniqueConstraint(name = "uq_work_schedule_employee_date",
                columnNames = { "employee_id", "schedule_date" }))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class WorkSchedule extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "employee_id", nullable = false)
    private Long employeeId;

    @Column(name = "employee_code", length = 50)
    private String employeeCode;

    @Column(name = "employee_name", length = 150)
    private String employeeName;

    @Column(name = "department_id")
    private Long departmentId;

    @Column(name = "department_name", length = 150)
    private String departmentName;

    @Column(name = "work_shift_id", nullable = false)
    private Long workShiftId;

    @Column(name = "work_shift_name", length = 100)
    private String workShiftName;

    @Column(name = "schedule_date", nullable = false)
    private LocalDate scheduleDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private WorkScheduleStatus status;

    @Column(name = "notes", length = 500)
    private String notes;

    @PrePersist
    public void prePersist() {
        if (status == null) {
            status = WorkScheduleStatus.SCHEDULED;
        }
    }
}

