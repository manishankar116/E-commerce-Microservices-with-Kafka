package com.manisankar.ecommerce.events;

import java.time.Instant;
import java.util.UUID;

public record InventoryReservedEvent(UUID eventId, UUID orderId, UUID productId, int quantity,
                                     Instant createdAt, int eventVersion) {
}
