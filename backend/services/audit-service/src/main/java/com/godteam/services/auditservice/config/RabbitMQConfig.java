package com.godteam.services.auditservice.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ Configuration for Audit Service
 * Consumes events from audit exchange
 */
@Configuration
public class RabbitMQConfig {

    // Exchange names
    public static final String AUDIT_EXCHANGE = "audit.exchange";

    // Queue names
    public static final String AUDIT_EMPLOYEE_QUEUE = "audit.employee.queue";
    public static final String AUDIT_LEAVE_QUEUE = "audit.leave.queue";
    public static final String AUDIT_PAYROLL_QUEUE = "audit.payroll.queue";

    // Routing keys
    public static final String AUDIT_EMPLOYEE_ROUTING_KEY = "audit.employee";
    public static final String AUDIT_LEAVE_ROUTING_KEY = "audit.leave";
    public static final String AUDIT_PAYROLL_ROUTING_KEY = "audit.payroll";

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter());
        return template;
    }

    // Audit Exchange (Topic Exchange)
    @Bean
    public TopicExchange auditExchange() {
        return new TopicExchange(AUDIT_EXCHANGE, true, false);
    }

    // Employee Audit Queue
    @Bean
    public Queue auditEmployeeQueue() {
        return QueueBuilder.durable(AUDIT_EMPLOYEE_QUEUE).build();
    }

    @Bean
    public Binding auditEmployeeBinding() {
        return BindingBuilder
                .bind(auditEmployeeQueue())
                .to(auditExchange())
                .with(AUDIT_EMPLOYEE_ROUTING_KEY);
    }

    // Leave Audit Queue
    @Bean
    public Queue auditLeaveQueue() {
        return QueueBuilder.durable(AUDIT_LEAVE_QUEUE).build();
    }

    @Bean
    public Binding auditLeaveBinding() {
        return BindingBuilder
                .bind(auditLeaveQueue())
                .to(auditExchange())
                .with(AUDIT_LEAVE_ROUTING_KEY);
    }

    // Payroll Audit Queue
    @Bean
    public Queue auditPayrollQueue() {
        return QueueBuilder.durable(AUDIT_PAYROLL_QUEUE).build();
    }

    @Bean
    public Binding auditPayrollBinding() {
        return BindingBuilder
                .bind(auditPayrollQueue())
                .to(auditExchange())
                .with(AUDIT_PAYROLL_ROUTING_KEY);
    }
}


