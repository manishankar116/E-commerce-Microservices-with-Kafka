package com.manisankar.ecommerce.notification;

import tools.jackson.databind.ObjectMapper;
import com.manisankar.ecommerce.events.OrderCancelledEvent;
import com.manisankar.ecommerce.events.OrderConfirmedEvent;
import com.manisankar.ecommerce.events.PaymentCompletedEvent;
import com.manisankar.ecommerce.events.PaymentFailedEvent;
import com.manisankar.ecommerce.messaging.Topics;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
class NotificationEventListener {
    private final ObjectMapper objectMapper;
    private final NotificationService service;

    NotificationEventListener(ObjectMapper objectMapper, NotificationService service) {
        this.objectMapper = objectMapper;
        this.service = service;
    }

    @KafkaListener(topics = Topics.PAYMENT_COMPLETED, groupId = "notification-service")
    void paymentCompleted(String json) throws Exception {
        service.paymentCompleted(objectMapper.readValue(json, PaymentCompletedEvent.class));
    }

    @KafkaListener(topics = Topics.PAYMENT_FAILED, groupId = "notification-service")
    void paymentFailed(String json) throws Exception {
        service.paymentFailed(objectMapper.readValue(json, PaymentFailedEvent.class));
    }

    @KafkaListener(topics = Topics.ORDER_CONFIRMED, groupId = "notification-service")
    void orderConfirmed(String json) throws Exception {
        service.orderConfirmed(objectMapper.readValue(json, OrderConfirmedEvent.class));
    }

    @KafkaListener(topics = Topics.ORDER_CANCELLED, groupId = "notification-service")
    void orderCancelled(String json) throws Exception {
        service.orderCancelled(objectMapper.readValue(json, OrderCancelledEvent.class));
    }
}
