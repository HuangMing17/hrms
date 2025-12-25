package com.godteam.services.attendanceservice.config;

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
     */
    @Bean
    @LoadBalanced
    @Primary
    public RestTemplate loadBalancedRestTemplate() {
        return new RestTemplate();
    }

    /**
     * RestTemplate không có LoadBalancer cho direct URL calls
     */
    @Bean(name = "directRestTemplate")
    public RestTemplate directRestTemplate() {
        return new RestTemplate();
    }
}
