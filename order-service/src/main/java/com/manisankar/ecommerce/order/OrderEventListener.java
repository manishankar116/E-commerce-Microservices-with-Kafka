package com.manisankar.ecommerce.order;

import tools.jackson.databind.ObjectMapper;
import com.manisankar.ecommerce.events.InventoryRejectedEvent;
import com.manisankar.ecommerce.events.InventoryReservedEvent;
import com.manisankar.ecommerce.events.PaymentCompletedEvent;
import com.manisankar.ecommerce.events.PaymentFailedEvent;
import com.manisankar.ecommerce.messaging.Topics;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
class OrderEventListener {
    private final ObjectMapper objectMapper;
    private final OrderService service;

    OrderEventListener(ObjectMapper objectMapper, OrderService service) {
        this.objectMapper = objectMapper;
        this.service = service;
    }

    @KafkaListener(topics = Topics.PAYMENT_COMPLETED, groupId = "order-service")
    void paymentCompleted(String json) throws Exception {
        service.paymentCompleted(objectMapper.readValue(json, PaymentCompletedEvent.class));
    }

    @KafkaListener(topics = Topics.PAYMENT_FAILED, groupId = "order-service")
    void paymentFailed(String json) throws Exception {
        service.paymentFailed(objectMapper.readValue(json, PaymentFailedEvent.class));
    }

    @KafkaListener(topics = Topics.INVENTORY_RESERVED, groupId = "order-service")
    void inventoryReserved(String json) throws Exception {
        service.inventoryReserved(objectMapper.readValue(json, InventoryReservedEvent.class));
    }

    @KafkaListener(topics = Topics.INVENTORY_REJECTED, groupId = "order-service")
    void inventoryRejected(String json) throws Exception {
        service.inventoryRejected(objectMapper.readValue(json, InventoryRejectedEvent.class));
    }
}
