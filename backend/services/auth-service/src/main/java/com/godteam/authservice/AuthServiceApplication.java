package com.godteam.authservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Authentication Service Application
 * Quản lý authentication, authorization và JWT tokens
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@SpringBootApplication
public class AuthServiceApplication {
    public static void main(String[] args) {
        // Disable JMX để tránh port conflict khi chạy nhiều services
        System.setProperty("spring.jmx.enabled", "false");
        System.setProperty("com.sun.management.jmxremote", "false");

        SpringApplication.run(AuthServiceApplication.class, args);
    }
}
