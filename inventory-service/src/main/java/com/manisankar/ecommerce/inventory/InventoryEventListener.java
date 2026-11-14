package com.manisankar.ecommerce.inventory;

import tools.jackson.databind.ObjectMapper;
import com.manisankar.ecommerce.events.OrderCancelledEvent;
import com.manisankar.ecommerce.events.OrderCreatedEvent;
import com.manisankar.ecommerce.messaging.Topics;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
class InventoryEventListener {
    private final ObjectMapper objectMapper;
    private final InventoryService service;

    InventoryEventListener(ObjectMapper objectMapper, InventoryService service) {
        this.objectMapper = objectMapper;
        this.service = service;
    }

    @KafkaListener(topics = Topics.ORDER_CREATED, groupId = "inventory-service")
    void orderCreated(String json) throws Exception {
        service.reserve(objectMapper.readValue(json, OrderCreatedEvent.class));
    }

    @KafkaListener(topics = Topics.ORDER_CANCELLED, groupId = "inventory-service")
    void orderCancelled(String json) throws Exception {
        service.compensate(objectMapper.readValue(json, OrderCancelledEvent.class));
    }
}
