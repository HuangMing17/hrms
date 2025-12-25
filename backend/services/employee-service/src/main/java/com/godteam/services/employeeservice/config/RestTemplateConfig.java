package com.godteam.services.employeeservice.config;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.web.client.RestTemplate;

/**
 * Configuration cho RestTemplate
 * 
 * @author HRMS Team
 * @version 1.0.0
 */
@Configuration
public class RestTemplateConfig {

    /**
     * RestTemplate với LoadBalancer cho service discovery
     * Sử dụng service name: http://auth-service/...
     */
    @Bean
    @LoadBalanced
    @Primary
    public RestTemplate loadBalancedRestTemplate() {
        return new RestTemplate();
    }

    /**
     * RestTemplate không có LoadBalancer cho direct URL calls
     * Sử dụng direct URL: http://localhost:8081/...
     */
    @Bean(name = "directRestTemplate")
    public RestTemplate directRestTemplate() {
        return new RestTemplate();
    }
}
