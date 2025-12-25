package com.godteam.services.employeeservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Employee Management Service
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@SpringBootApplication
@EnableJpaAuditing
public class EmployeeServiceApplication {
    public static void main(String[] args) {
        // Disable JMX để tránh port conflict khi chạy nhiều services
        // System properties được set trước khi Spring Boot khởi động, IDE không thể
        // override
        System.setProperty("spring.jmx.enabled", "false");
        System.setProperty("com.sun.management.jmxremote", "false");

        SpringApplication.run(EmployeeServiceApplication.class, args);
    }
}
