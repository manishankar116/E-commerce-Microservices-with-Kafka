package com.manisankar.ecommerce.events;

import java.time.Instant;
import java.util.UUID;

public record InventoryRejectedEvent(UUID eventId, UUID orderId, UUID productId, int quantity,
                                     String reason, Instant createdAt, int eventVersion) {
}
