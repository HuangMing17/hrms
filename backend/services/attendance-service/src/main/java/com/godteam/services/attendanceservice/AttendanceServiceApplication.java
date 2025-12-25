package com.godteam.services.attendanceservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Attendance Management Service
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@SpringBootApplication
@EnableJpaAuditing
public class AttendanceServiceApplication {
    public static void main(String[] args) {
        System.setProperty("spring.jmx.enabled", "false");
        System.setProperty("com.sun.management.jmxremote", "false");
        // Disable JMX để tránh port conflict khi chạy nhiều services

        SpringApplication.run(AttendanceServiceApplication.class, args);
    }
}
