package com.manisankar.ecommerce.inventory;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "inventory_reservations",
        uniqueConstraints = @UniqueConstraint(name = "uk_reservation_order_product", columnNames = {"order_id", "product_id"}),
        indexes = @Index(name = "idx_reservations_order", columnList = "order_id"))
public class InventoryReservation {
    @Id
    private UUID id;
    @Column(name = "order_id", nullable = false, updatable = false)
    private UUID orderId;
    @Column(name = "product_id", nullable = false, updatable = false)
    private UUID productId;
    @Column(nullable = false)
    private int quantity;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReservationStatus status;
    @Column(length = 300)
    private String reason;
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected InventoryReservation() {
    }

    InventoryReservation(UUID orderId, UUID productId, int quantity, ReservationStatus status, String reason) {
        this.id = UUID.randomUUID();
        this.orderId = orderId;
        this.productId = productId;
        this.quantity = quantity;
        this.status = status;
        this.reason = reason;
    }

    void release() {
        if (status == ReservationStatus.RESERVED) status = ReservationStatus.RELEASED;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public UUID getOrderId() { return orderId; }
    public UUID getProductId() { return productId; }
    public int getQuantity() { return quantity; }
    public ReservationStatus getStatus() { return status; }
    public String getReason() { return reason; }
}

enum ReservationStatus { RESERVED, REJECTED, RELEASED }
