package com.manisankar.ecommerce.inventory;

import com.manisankar.ecommerce.events.InventoryRejectedEvent;
import com.manisankar.ecommerce.events.InventoryReservedEvent;
import com.manisankar.ecommerce.events.OrderCancelledEvent;
import com.manisankar.ecommerce.events.OrderCreatedEvent;
import com.manisankar.ecommerce.messaging.Topics;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
class InventoryService {
    private final InventoryRepository inventory;
    private final ReservationRepository reservations;
    private final KafkaTemplate<String, Object> kafka;

    InventoryService(InventoryRepository inventory, ReservationRepository reservations, KafkaTemplate<String, Object> kafka) {
        this.inventory = inventory;
        this.reservations = reservations;
        this.kafka = kafka;
    }

    @Transactional
    void reserve(OrderCreatedEvent event) {
        InventoryReservation reservation = reservations.findByOrderIdAndProductId(event.orderId(), event.productId())
                .orElseGet(() -> createReservation(event));
        if (reservation.getStatus() == ReservationStatus.RESERVED) {
            publish(Topics.INVENTORY_RESERVED, event.orderId(), new InventoryReservedEvent(UUID.randomUUID(),
                    event.orderId(), event.productId(), event.quantity(), Instant.now(), 1));
        } else {
            publish(Topics.INVENTORY_REJECTED, event.orderId(), new InventoryRejectedEvent(UUID.randomUUID(),
                    event.orderId(), event.productId(), event.quantity(), reservation.getReason(), Instant.now(), 1));
        }
    }

    @Transactional
    void compensate(OrderCancelledEvent event) {
        reservations.findByOrderIdAndProductId(event.orderId(), event.productId())
                .filter(reservation -> reservation.getStatus() == ReservationStatus.RESERVED)
                .ifPresent(reservation -> {
                    InventoryItem item = inventory.findByIdForUpdate(reservation.getProductId())
                            .orElseThrow(() -> new IllegalStateException("Inventory item missing during compensation"));
                    item.release(reservation.getQuantity());
                    reservation.release();
                });
    }

    @Transactional(readOnly = true)
    InventoryItem get(UUID productId) {
        return inventory.findById(productId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Inventory item not found"));
    }

    @Transactional
    InventoryItem setQuantity(UUID productId, int quantity) {
        InventoryItem item = inventory.findByIdForUpdate(productId)
                .orElseGet(() -> new InventoryItem(productId, quantity));
        if (item.getQuantity() != quantity) item.setQuantity(quantity);
        return inventory.save(item);
    }

    private InventoryReservation createReservation(OrderCreatedEvent event) {
        InventoryItem item = inventory.findByIdForUpdate(event.productId()).orElse(null);
        if (item == null || item.getQuantity() < event.quantity()) {
            return reservations.save(new InventoryReservation(event.orderId(), event.productId(), event.quantity(),
                    ReservationStatus.REJECTED, item == null ? "Product has no inventory record" : "Insufficient stock"));
        }
        item.reserve(event.quantity());
        return reservations.save(new InventoryReservation(event.orderId(), event.productId(), event.quantity(),
                ReservationStatus.RESERVED, null));
    }

    private void publish(String topic, UUID orderId, Object event) {
        try {
            kafka.send(topic, orderId.toString(), event).get(10, TimeUnit.SECONDS);
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to publish " + topic + " for order " + orderId, exception);
        }
    }
}
