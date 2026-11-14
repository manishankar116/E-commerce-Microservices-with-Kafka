package com.manisankar.ecommerce.events;

import java.time.Instant;
import java.util.UUID;

public record PaymentFailedEvent(UUID eventId, UUID orderId, UUID customerId, String reason, Instant createdAt, int eventVersion) {
}
