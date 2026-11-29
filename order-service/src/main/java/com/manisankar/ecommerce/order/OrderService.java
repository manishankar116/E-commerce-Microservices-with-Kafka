package com.manisankar.ecommerce.order;

import com.manisankar.ecommerce.events.*;
import com.manisankar.ecommerce.messaging.Topics;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
class OrderService {
    private final OrderRepository orders;
    private final KafkaTemplate<String, Object> kafka;

    OrderService(OrderRepository orders, KafkaTemplate<String, Object> kafka) {
        this.orders = orders;
        this.kafka = kafka;
    }

    @Transactional
    OrderEntity create(CreateOrderRequest request) {
        OrderEntity order = orders.save(new OrderEntity(request.customerId(), request.productId(),
                request.quantity(), request.totalAmount()));
        publish(Topics.ORDER_CREATED, order.getId(), new OrderCreatedEvent(UUID.randomUUID(), order.getId(),
                order.getCustomerId(), order.getProductId(), order.getQuantity(), order.getTotalAmount(),
                Instant.now(), 1));
        publish(Topics.AUDIT_CREATED,order.getId(), new AuditCreatedEvent(UUID.randomUUID(), "ORDER_CREATED", new Date(), "Order-Service"));
        return order;
    }

    @Transactional(readOnly = true)
    OrderEntity get(UUID id) {
        publish(Topics.AUDIT_CREATED, id, new AuditCreatedEvent(UUID.randomUUID(), "ORDER_FETCHED", new Date(), "Order-Service"));
        return orders.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
    }

    @Transactional(readOnly = true)
    List<OrderEntity> getAll() {
        publish(Topics.AUDIT_CREATED, null, new AuditCreatedEvent(UUID.randomUUID(), "ALL_ORDERS_FETCHED", new Date(), "Order-Service"));
        return orders.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    List<OrderEntity> getByCustomer(UUID customerId) {
        publish(Topics.AUDIT_CREATED, null, new AuditCreatedEvent(UUID.randomUUID(), "ORDERS_BY_CUSTOMER_FETCHED", new Date(), "Order-Service"));
        return orders.findByCustomerIdOrderByCreatedAtDesc(customerId);
    }

    @Transactional
    void paymentCompleted(PaymentCompletedEvent event) {
        OrderEntity order = getForEvent(event.orderId());
        publish(Topics.AUDIT_CREATED, event.orderId(), new AuditCreatedEvent(UUID.randomUUID(), "PAYMENT_COMPLETED", new Date(), "Order-Service"));
        if (order.applyPayment(true, null)) finishAndPublish(order);
    }

    @Transactional
    void paymentFailed(PaymentFailedEvent event) {
        OrderEntity order = getForEvent(event.orderId());
        publish(Topics.AUDIT_CREATED, event.orderId(), new AuditCreatedEvent(UUID.randomUUID(), "PAYMENT_FAILED", new Date(), "Order-Service"));
        if (order.applyPayment(false, event.reason())) finishAndPublish(order);
    }

    @Transactional
    void inventoryReserved(InventoryReservedEvent event) {
        OrderEntity order = getForEvent(event.orderId());
        publish(Topics.AUDIT_CREATED, event.orderId(), new AuditCreatedEvent(UUID.randomUUID(), "INVENTORY_RESERVED", new Date(), "Order-Service"));
        if (order.applyInventory(true, null)) finishAndPublish(order);
    }

    @Transactional
    void inventoryRejected(InventoryRejectedEvent event) {
        OrderEntity order = getForEvent(event.orderId());
        publish(Topics.AUDIT_CREATED, event.orderId(), new AuditCreatedEvent(UUID.randomUUID(), "INVENTORY_REJECTED", new Date(), "Order-Service"));
        if (order.applyInventory(false, event.reason())) finishAndPublish(order);
    }

    private OrderEntity getForEvent(UUID id) {
        return orders.findById(id).orElseThrow(() -> new IllegalStateException("Received event for unknown order " + id));
    }

    private void finishAndPublish(OrderEntity order) {
        if (order.finishSaga()) {
            if (order.getStatus() == OrderStatus.CONFIRMED) {
                publish(Topics.ORDER_CONFIRMED, order.getId(), new OrderConfirmedEvent(UUID.randomUUID(),
                        order.getId(), order.getCustomerId(), Instant.now(), 1));
            } else {
                publish(Topics.ORDER_CANCELLED, order.getId(), new OrderCancelledEvent(UUID.randomUUID(),
                        order.getId(), order.getCustomerId(), order.getProductId(), order.getFailureReason(), Instant.now(), 1));
            }
        }
    }

    private void publish(String topic, UUID orderId, Object event) {
        try {
            String key = orderId == null ? null : orderId.toString();
            kafka.send(topic, key, event).get(10, TimeUnit.SECONDS);
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to publish " + topic + " for order " + orderId, exception);
        }
    }
}
