package com.manisankar.ecommerce.events;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentCompletedEvent(UUID eventId, UUID orderId, UUID customerId, UUID paymentId, BigDecimal amount,
                                    String paymentStatus, Instant createdAt, int eventVersion) {
}
