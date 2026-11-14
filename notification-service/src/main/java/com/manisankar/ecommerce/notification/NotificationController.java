package com.manisankar.ecommerce.notification;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/notifications")
class NotificationController {
    private final NotificationService service;

    NotificationController(NotificationService service) {
        this.service = service;
    }

    @GetMapping("/order/{orderId}")
    List<NotificationResponse> getByOrder(@PathVariable UUID orderId) {
        return service.getByOrder(orderId).stream().map(NotificationResponse::from).toList();
    }
}

record NotificationResponse(UUID id, UUID eventId, UUID orderId, UUID customerId,
                            String eventType, String message, Instant createdAt) {
    static NotificationResponse from(NotificationLog notification) {
        return new NotificationResponse(notification.getId(), notification.getEventId(), notification.getOrderId(),
                notification.getCustomerId(), notification.getEventType(), notification.getMessage(),
                notification.getCreatedAt());
    }
}
