package com.godteam.services.payrollservice.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ Configuration for Payroll Service
 * Publishes email events and consumes them
 */
@Configuration
public class RabbitMQConfig {

    // Exchange names
    public static final String EMAIL_EXCHANGE = "email.exchange";
    public static final String AUDIT_EXCHANGE = "audit.exchange";

    // Email routing keys
    public static final String PAYSLIP_EMAIL_ROUTING_KEY = "email.payslip.requested";

    // Audit routing keys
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

    // Email Exchange (Topic Exchange)
    @Bean
    public TopicExchange emailExchange() {
        return new TopicExchange(EMAIL_EXCHANGE, true, false);
    }

    // Email Queue for Payslip
    @Bean
    public Queue payslipEmailQueue() {
        return QueueBuilder.durable("email.payslip.queue").build();
    }

    // Binding
    @Bean
    public Binding payslipEmailBinding() {
        return BindingBuilder
                .bind(payslipEmailQueue())
                .to(emailExchange())
                .with(PAYSLIP_EMAIL_ROUTING_KEY);
    }

    // Audit Exchange (Topic Exchange)
    @Bean
    public TopicExchange auditExchange() {
        return new TopicExchange(AUDIT_EXCHANGE, true, false);
    }
}


