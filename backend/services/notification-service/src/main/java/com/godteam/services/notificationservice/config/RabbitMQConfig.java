package com.godteam.services.notificationservice.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ Configuration for Notification Service
 * Consumes events from notification exchange
 */
@Configuration
public class RabbitMQConfig {

    // Exchange names
    public static final String NOTIFICATION_EXCHANGE = "notification.exchange";

    // Queue names
    public static final String LEAVE_APPROVED_QUEUE = "notification.leave.approved.queue";
    public static final String LEAVE_REJECTED_QUEUE = "notification.leave.rejected.queue";
    public static final String LEAVE_CREATED_QUEUE = "notification.leave.created.queue";
    public static final String EMPLOYEE_CREATED_QUEUE = "notification.employee.created.queue";
    public static final String EMPLOYEE_UPDATED_QUEUE = "notification.employee.updated.queue";

    // Routing keys
    public static final String LEAVE_APPROVED_ROUTING_KEY = "notification.leave.approved";
    public static final String LEAVE_REJECTED_ROUTING_KEY = "notification.leave.rejected";
    public static final String LEAVE_CREATED_ROUTING_KEY = "notification.leave.created";
    public static final String EMPLOYEE_CREATED_ROUTING_KEY = "notification.employee.created";
    public static final String EMPLOYEE_UPDATED_ROUTING_KEY = "notification.employee.updated";

    @Bean
    public MessageConverter jsonMessageConverter() {
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter(objectMapper);
        return converter;
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter());
        return template;
    }

    // Notification Exchange (Topic Exchange)
    @Bean
    public TopicExchange notificationExchange() {
        return new TopicExchange(NOTIFICATION_EXCHANGE, true, false);
    }

    // Leave Approved Queue
    @Bean
    public Queue leaveApprovedQueue() {
        return QueueBuilder.durable(LEAVE_APPROVED_QUEUE).build();
    }

    @Bean
    public Binding leaveApprovedBinding() {
        return BindingBuilder
                .bind(leaveApprovedQueue())
                .to(notificationExchange())
                .with(LEAVE_APPROVED_ROUTING_KEY);
    }

    // Leave Rejected Queue
    @Bean
    public Queue leaveRejectedQueue() {
        return QueueBuilder.durable(LEAVE_REJECTED_QUEUE).build();
    }

    @Bean
    public Binding leaveRejectedBinding() {
        return BindingBuilder
                .bind(leaveRejectedQueue())
                .to(notificationExchange())
                .with(LEAVE_REJECTED_ROUTING_KEY);
    }

    // Leave Created Queue
    @Bean
    public Queue leaveCreatedQueue() {
        return QueueBuilder.durable(LEAVE_CREATED_QUEUE).build();
    }

    @Bean
    public Binding leaveCreatedBinding() {
        return BindingBuilder
                .bind(leaveCreatedQueue())
                .to(notificationExchange())
                .with(LEAVE_CREATED_ROUTING_KEY);
    }

    // Employee Created Queue
    @Bean
    public Queue employeeCreatedQueue() {
        return QueueBuilder.durable(EMPLOYEE_CREATED_QUEUE).build();
    }

    @Bean
    public Binding employeeCreatedBinding() {
        return BindingBuilder
                .bind(employeeCreatedQueue())
                .to(notificationExchange())
                .with(EMPLOYEE_CREATED_ROUTING_KEY);
    }

    // Employee Updated Queue
    @Bean
    public Queue employeeUpdatedQueue() {
        return QueueBuilder.durable(EMPLOYEE_UPDATED_QUEUE).build();
    }

    @Bean
    public Binding employeeUpdatedBinding() {
        return BindingBuilder
                .bind(employeeUpdatedQueue())
                .to(notificationExchange())
                .with(EMPLOYEE_UPDATED_ROUTING_KEY);
    }
}


