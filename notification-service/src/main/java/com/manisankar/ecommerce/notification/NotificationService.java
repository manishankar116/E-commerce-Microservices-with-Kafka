package com.manisankar.ecommerce.notification;

import com.manisankar.ecommerce.events.OrderCancelledEvent;
import com.manisankar.ecommerce.events.OrderConfirmedEvent;
import com.manisankar.ecommerce.events.PaymentCompletedEvent;
import com.manisankar.ecommerce.events.PaymentFailedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
class NotificationService {
    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private final NotificationRepository notifications;

    NotificationService(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    @Transactional
    void paymentCompleted(PaymentCompletedEvent event) {
        record(event.eventId(), event.orderId(), event.customerId(), "PAYMENT_COMPLETED",
                "Payment completed for " + event.amount());
    }

    @Transactional
    void paymentFailed(PaymentFailedEvent event) {
        record(event.eventId(), event.orderId(), event.customerId(), "PAYMENT_FAILED",
                "Payment failed: " + event.reason());
    }

    @Transactional
    void orderConfirmed(OrderConfirmedEvent event) {
        record(event.eventId(), event.orderId(), event.customerId(), "ORDER_CONFIRMED",
                "Order " + event.orderId() + " confirmed");
    }

    @Transactional
    void orderCancelled(OrderCancelledEvent event) {
        record(event.eventId(), event.orderId(), event.customerId(), "ORDER_CANCELLED",
                "Order " + event.orderId() + " cancelled: " + event.reason());
    }

    @Transactional(readOnly = true)
    List<NotificationLog> getByOrder(UUID orderId) {
        return notifications.findByOrderIdOrderByCreatedAtDesc(orderId);
    }

    private void record(UUID eventId, UUID orderId, UUID customerId, String type, String message) {
        if (notifications.existsByEventId(eventId)) return;
        NotificationLog notification = notifications.save(new NotificationLog(eventId, orderId, customerId, type, message));
        log.info("Simulated notification: type={}, orderId={}, customerId={}, message={}",
                type, orderId, customerId, notification.getMessage());
    }
}
