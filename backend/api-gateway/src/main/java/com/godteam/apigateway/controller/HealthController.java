package com.godteam.apigateway.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.Map;

/**
 * Health check controller cho API Gateway
 * Sử dụng Reactive WebFlux thay vì Spring MVC
 */
@RestController
@RequestMapping("/api/health")
public class HealthController {

    @GetMapping
    public Mono<Map<String, Object>> health() {
        Map<String, Object> health = new HashMap<>();
        health.put("status", "UP");
        health.put("service", "api-gateway");
        health.put("timestamp", System.currentTimeMillis());
        return Mono.just(health);
    }
}
