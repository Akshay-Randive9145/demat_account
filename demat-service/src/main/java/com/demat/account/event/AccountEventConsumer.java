package com.demat.account.event;

import com.demat.account.event.AccountEvents.*;
import com.rabbitmq.client.Channel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Example consumer — in a real system this would be a separate microservice
 * (e.g. notification service, audit service). Included here to demonstrate
 * full round-trip: publish → consume → ack/nack with manual acknowledgement.
 */
@Component
@Slf4j
public class AccountEventConsumer {

    @RabbitListener(queues = "${rabbitmq.queues.created}", ackMode = "MANUAL")
    public void onAccountCreated(
            AccountCreatedEvent event,
            Channel channel,
            @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        try {
            log.info("[EVENT] Account created — accId: {}, custId: {}, pan: {}",
                    event.getAccId(), event.getCustId(), event.getPanNumber());
            // TODO: trigger KYC workflow, send welcome notification, etc.
            channel.basicAck(deliveryTag, false);
        } catch (Exception e) {
            log.error("[EVENT] Failed to process account.created event: {}", e.getMessage());
            channel.basicNack(deliveryTag, false, true); // requeue
        }
    }

    @RabbitListener(queues = "${rabbitmq.queues.updated}", ackMode = "MANUAL")
    public void onAccountUpdated(
            AccountUpdatedEvent event,
            Channel channel,
            @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        try {
            log.info("[EVENT] Account updated — accId: {}, by: {}",
                    event.getAccId(), event.getPerformedBy());
            // TODO: sync to audit log, update downstream systems
            channel.basicAck(deliveryTag, false);
        } catch (Exception e) {
            log.error("[EVENT] Failed to process account.updated event: {}", e.getMessage());
            channel.basicNack(deliveryTag, false, true);
        }
    }

    @RabbitListener(queues = "${rabbitmq.queues.deleted}", ackMode = "MANUAL")
    public void onAccountDeleted(
            AccountDeletedEvent event,
            Channel channel,
            @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {
        try {
            log.info("[EVENT] Account closed — accId: {}, by: {}",
                    event.getAccId(), event.getPerformedBy());
            // TODO: trigger settlement, notify exchanges
            channel.basicAck(deliveryTag, false);
        } catch (Exception e) {
            log.error("[EVENT] Failed to process account.deleted event: {}", e.getMessage());
            channel.basicNack(deliveryTag, false, false); // don't requeue — send to DLX
        }
    }
}
