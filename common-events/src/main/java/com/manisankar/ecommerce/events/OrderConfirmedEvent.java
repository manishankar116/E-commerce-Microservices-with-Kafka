package com.manisankar.ecommerce.events;

import java.time.Instant;
import java.util.UUID;

public record OrderConfirmedEvent(UUID eventId, UUID orderId, UUID customerId, Instant createdAt, int eventVersion) {
}
