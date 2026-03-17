package com.demat.account.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    @Value("${rabbitmq.exchange}")
    private String exchange;

    @Value("${rabbitmq.queues.created}")
    private String createdQueue;

    @Value("${rabbitmq.queues.updated}")
    private String updatedQueue;

    @Value("${rabbitmq.queues.deleted}")
    private String deletedQueue;

    @Value("${rabbitmq.routing-keys.created}")
    private String createdRoutingKey;

    @Value("${rabbitmq.routing-keys.updated}")
    private String updatedRoutingKey;

    @Value("${rabbitmq.routing-keys.deleted}")
    private String deletedRoutingKey;

    // ─── Exchange ─────────────────────────────────────────────────────────

    @Bean
    public TopicExchange dematExchange() {
        return ExchangeBuilder.topicExchange(exchange).durable(true).build();
    }

    // ─── Queues ───────────────────────────────────────────────────────────

    @Bean
    public Queue accountCreatedQueue() {
        return QueueBuilder.durable(createdQueue)
                .withArgument("x-dead-letter-exchange", exchange + ".dlx")
                .build();
    }

    @Bean
    public Queue accountUpdatedQueue() {
        return QueueBuilder.durable(updatedQueue)
                .withArgument("x-dead-letter-exchange", exchange + ".dlx")
                .build();
    }

    @Bean
    public Queue accountDeletedQueue() {
        return QueueBuilder.durable(deletedQueue)
                .withArgument("x-dead-letter-exchange", exchange + ".dlx")
                .build();
    }

    // ─── Bindings ─────────────────────────────────────────────────────────

    @Bean
    public Binding createdBinding() {
        return BindingBuilder.bind(accountCreatedQueue()).to(dematExchange()).with(createdRoutingKey);
    }

    @Bean
    public Binding updatedBinding() {
        return BindingBuilder.bind(accountUpdatedQueue()).to(dematExchange()).with(updatedRoutingKey);
    }

    @Bean
    public Binding deletedBinding() {
        return BindingBuilder.bind(accountDeletedQueue()).to(dematExchange()).with(deletedRoutingKey);
    }

    // ─── Serializer & Template ────────────────────────────────────────────

    @Bean
    public Jackson2JsonMessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter());
        template.setMandatory(true);
        return template;
    }
}
