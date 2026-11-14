package com.manisankar.ecommerce.order;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "orders", indexes = @Index(name = "idx_orders_customer_created", columnList = "customer_id,created_at"))
public class OrderEntity {
    @Id
    private UUID id;
    @Column(name = "customer_id", nullable = false)
    private UUID customerId;
    @Column(name = "product_id", nullable = false)
    private UUID productId;
    @Column(nullable = false)
    private int quantity;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalAmount;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StepStatus paymentStatus;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StepStatus inventoryStatus;
    @Column(length = 300)
    private String failureReason;
    @Column(nullable = false, updatable = false)
    private Instant createdAt;
    @Column(nullable = false)
    private Instant updatedAt;
    @Version
    private long version;

    protected OrderEntity() {
    }

    OrderEntity(UUID customerId, UUID productId, int quantity, BigDecimal totalAmount) {
        this.id = UUID.randomUUID();
        this.customerId = customerId;
        this.productId = productId;
        this.quantity = quantity;
        this.totalAmount = totalAmount;
        this.status = OrderStatus.PENDING;
        this.paymentStatus = StepStatus.WAITING;
        this.inventoryStatus = StepStatus.WAITING;
    }

    boolean applyPayment(boolean success, String reason) {
        if (paymentStatus != StepStatus.WAITING) return false;
        paymentStatus = success ? StepStatus.SUCCEEDED : StepStatus.FAILED;
        if (!success) failureReason = reason;
        return true;
    }

    boolean applyInventory(boolean success, String reason) {
        if (inventoryStatus != StepStatus.WAITING) return false;
        inventoryStatus = success ? StepStatus.SUCCEEDED : StepStatus.FAILED;
        if (!success) failureReason = reason;
        return true;
    }

    boolean finishSaga() {
        if (status != OrderStatus.PENDING || paymentStatus == StepStatus.WAITING || inventoryStatus == StepStatus.WAITING) {
            return false;
        }
        status = paymentStatus == StepStatus.SUCCEEDED && inventoryStatus == StepStatus.SUCCEEDED
                ? OrderStatus.CONFIRMED : OrderStatus.CANCELLED;
        return true;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getCustomerId() { return customerId; }
    public UUID getProductId() { return productId; }
    public int getQuantity() { return quantity; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public OrderStatus getStatus() { return status; }
    public StepStatus getPaymentStatus() { return paymentStatus; }
    public StepStatus getInventoryStatus() { return inventoryStatus; }
    public String getFailureReason() { return failureReason; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}

enum OrderStatus { PENDING, CONFIRMED, CANCELLED }
enum StepStatus { WAITING, SUCCEEDED, FAILED }
