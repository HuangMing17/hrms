package com.godteam.services.departmentservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Department and Position Management Service
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@SpringBootApplication
@EnableJpaAuditing
public class DepartmentServiceApplication {
    public static void main(String[] args) {
        // Disable JMX để tránh port conflict khi chạy nhiều services
        System.setProperty("spring.jmx.enabled", "false");
        System.setProperty("com.sun.management.jmxremote", "false");

        SpringApplication.run(DepartmentServiceApplication.class, args);
    }
}
