package com.manisankar.ecommerce.events;

import java.sql.Time;
import java.util.Date;
import java.util.UUID;

public record AuditCreatedEvent(UUID id,
                                String eventType,
                                Date createdAt,
                                String actionFrom) {}
