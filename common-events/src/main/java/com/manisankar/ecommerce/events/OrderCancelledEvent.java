package com.manisankar.ecommerce.events;

import java.time.Instant;
import java.util.UUID;

public record OrderCancelledEvent(UUID eventId, UUID orderId, UUID customerId, UUID productId, String reason,
                                 Instant createdAt, int eventVersion) {
}
