package com.godteam.authservice.config;

import com.godteam.authservice.entity.Role;
import com.godteam.authservice.entity.User;
import com.godteam.authservice.repository.RoleRepository;
import com.godteam.authservice.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * Data Initializer để tạo dữ liệu mặc định khi app khởi động
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) throws Exception {
        initializeRoles();
        initializeDefaultUsers();
    }

    /**
     * Khởi tạo các roles mặc định
     */
    private void initializeRoles() {
        log.info("Initializing default roles...");

        // Create ADMIN role
        if (!roleRepository.existsByName("ADMIN")) {
            Role adminRole = Role.builder()
                    .name("ADMIN")
                    .description("Administrator role with full access")
                    .isActive(true)
                    .build();
            roleRepository.save(adminRole);
            log.info("Created ADMIN role");
        }

        // Create EMPLOYEE role
        if (!roleRepository.existsByName("EMPLOYEE")) {
            Role employeeRole = Role.builder()
                    .name("EMPLOYEE")
                    .description("Employee role with basic access")
                    .isActive(true)
                    .build();
            roleRepository.save(employeeRole);
            log.info("Created EMPLOYEE role");
        }

        // Create MANAGER role
        if (!roleRepository.existsByName("MANAGER")) {
            Role managerRole = Role.builder()
                    .name("MANAGER")
                    .description("Manager role with elevated access")
                    .isActive(true)
                    .build();
            roleRepository.save(managerRole);
            log.info("Created MANAGER role");
        }

        // Create HR role
        if (!roleRepository.existsByName("HR")) {
            Role hrRole = Role.builder()
                    .name("HR")
                    .description("HR role with human resources access")
                    .isActive(true)
                    .build();
            roleRepository.save(hrRole);
            log.info("Created HR role");
        }

        log.info("Default roles initialization completed");
    }

    /**
     * Khởi tạo các users mặc định
     */
    private void initializeDefaultUsers() {
        log.info("Initializing default users...");

        // Create admin user
        if (!userRepository.existsByUsername("admin")) {
            Role adminRole = roleRepository.findByName("ADMIN")
                    .orElseThrow(() -> new RuntimeException("ADMIN role not found"));

            User adminUser = User.builder()
                    .username("admin")
                    .email("admin@hrms.com")
                    .password(passwordEncoder.encode("admin123"))
                    .firstName("System")
                    .lastName("Administrator")
                    .isActive(true)
                    .isLocked(false)
                    .failedLoginAttempts(0)
                    .passwordChangedAt(LocalDateTime.now())
                    .build();

            adminUser.addRole(adminRole);
            userRepository.save(adminUser);
            log.info("Created default admin user (username: admin, password: admin123)");
        }

        log.info("Default users initialization completed");
    }
}
