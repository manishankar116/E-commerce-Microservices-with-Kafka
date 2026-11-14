package com.manisankar.ecommerce.payment;

import tools.jackson.databind.ObjectMapper;
import com.manisankar.ecommerce.events.OrderCancelledEvent;
import com.manisankar.ecommerce.events.OrderCreatedEvent;
import com.manisankar.ecommerce.messaging.Topics;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
class PaymentEventListener {
    private final ObjectMapper objectMapper;
    private final PaymentService service;

    PaymentEventListener(ObjectMapper objectMapper, PaymentService service) {
        this.objectMapper = objectMapper;
        this.service = service;
    }

    @KafkaListener(topics = Topics.ORDER_CREATED, groupId = "payment-service")
    void orderCreated(String json) throws Exception {
        service.process(objectMapper.readValue(json, OrderCreatedEvent.class));
    }

    @KafkaListener(topics = Topics.ORDER_CANCELLED, groupId = "payment-service")
    void orderCancelled(String json) throws Exception {
        service.compensate(objectMapper.readValue(json, OrderCancelledEvent.class));
    }
}
