package com.manisankar.ecommerce;

import com.manisankar.ecommerce.events.AuditCreatedEvent;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

    public final AuditRepository repository;

    public AuditService(AuditRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public Audit audit(AuditCreatedEvent event) {
        return repository.save(new Audit(event.id(), event.eventType(), event.createdAt(), event.actionFrom()));
    }
}
