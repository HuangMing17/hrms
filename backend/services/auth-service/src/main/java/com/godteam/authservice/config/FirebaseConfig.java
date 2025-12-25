package com.godteam.authservice.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Firebase Configuration
 * Khởi tạo Firebase Admin SDK
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Slf4j
@Configuration
public class FirebaseConfig {

    @Value("${firebase.config.file:firebase-service-account.json}")
    private String firebaseConfigPath;

    @Value("${firebase.database.url:}")
    private String firebaseDatabaseUrl;

    /**
     * Initialize Firebase App
     */
    @Bean
    public FirebaseApp initializeFirebase() {
        try {
            // Check if Firebase already initialized
            if (FirebaseApp.getApps().isEmpty()) {
                InputStream serviceAccount;
                
                try {
                    // Try to load from classpath first
                    serviceAccount = new ClassPathResource(firebaseConfigPath).getInputStream();
                    log.info("Loading Firebase config from classpath: {}", firebaseConfigPath);
                } catch (Exception e) {
                    // If not in classpath, try file system
                    log.warn("Could not load Firebase config from classpath, trying file system");
                    serviceAccount = new FileInputStream(firebaseConfigPath);
                }

                FirebaseOptions.Builder optionsBuilder = FirebaseOptions.builder()
                        .setCredentials(GoogleCredentials.fromStream(serviceAccount));

                // Add database URL if provided
                if (firebaseDatabaseUrl != null && !firebaseDatabaseUrl.isEmpty()) {
                    optionsBuilder.setDatabaseUrl(firebaseDatabaseUrl);
                }

                FirebaseOptions options = optionsBuilder.build();
                FirebaseApp app = FirebaseApp.initializeApp(options);
                
                log.info("Firebase Admin SDK initialized successfully");
                return app;
            } else {
                log.info("Firebase Admin SDK already initialized");
                return FirebaseApp.getInstance();
            }
        } catch (IOException e) {
            log.error("Error initializing Firebase Admin SDK. " +
                    "Make sure firebase-service-account.json is in the classpath or provide valid path", e);
            log.warn("Firebase features will be disabled");
            return null;
        }
    }
}

