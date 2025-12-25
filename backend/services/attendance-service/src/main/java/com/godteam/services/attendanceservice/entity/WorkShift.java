package com.godteam.services.attendanceservice.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.Duration;
import java.time.LocalTime;

/**
 * Entity đại diện cho ca làm việc
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Entity
@Table(name = "work_shifts")
@Data
@EqualsAndHashCode(callSuper = false)
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WorkShift extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String name; // MORNING, AFTERNOON, NIGHT

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(name = "break_duration")
    private Duration breakDuration;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean active = true;
}
