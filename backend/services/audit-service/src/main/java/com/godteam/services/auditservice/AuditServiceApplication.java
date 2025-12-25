package com.godteam.services.auditservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Audit and Reporting Service
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@SpringBootApplication
@EnableJpaAuditing
public class AuditServiceApplication {
    public static void main(String[] args) {
        System.setProperty("spring.jmx.enabled", "false");
        System.setProperty("com.sun.management.jmxremote", "false");
        // Disable JMX để tránh port conflict khi chạy nhiều services

        SpringApplication.run(AuditServiceApplication.class, args);
    }
}
