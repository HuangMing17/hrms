package com.godteam.services.attendanceservice.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration cho Attendance Service
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Data
@Configuration
@EnableConfigurationProperties
@ConfigurationProperties(prefix = "attendance")
public class AttendanceConfig {

    private Tolerance tolerance = new Tolerance();

    @Data
    public static class Tolerance {
        /**
         * Số phút cho phép muộn khi check-in (mặc định: 15 phút)
         * Nếu muộn > giá trị này → status = LATE
         */
        private Integer checkInLateMinutes = 15;

        /**
         * Số phút cho phép sớm tối đa khi check-in (mặc định: 30 phút)
         * Nếu sớm > giá trị này → vẫn cho phép nhưng log warning
         */
        private Integer checkInEarlyMaxMinutes = 30;

        /**
         * Số phút cho phép về sớm khi check-out (mặc định: 15 phút)
         * Nếu về sớm > giá trị này → status = EARLY_DEPARTURE
         */
        private Integer checkOutEarlyMinutes = 15;
    }
}

