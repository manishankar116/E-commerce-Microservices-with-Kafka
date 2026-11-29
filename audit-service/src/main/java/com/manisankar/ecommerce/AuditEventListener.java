package com.manisankar.ecommerce;

import com.manisankar.ecommerce.events.AuditCreatedEvent;
import com.manisankar.ecommerce.messaging.Topics;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
public class AuditEventListener {

    private final AuditService service;
    private ObjectMapper objectMapper;

    public AuditEventListener(AuditService service, ObjectMapper objectMapper) {
        this.service = service;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = Topics.AUDIT_CREATED, groupId = "audit-service")
    public void audit(String json) throws Exception {
        service.audit(objectMapper.readValue(json, AuditCreatedEvent.class));
    }
}
