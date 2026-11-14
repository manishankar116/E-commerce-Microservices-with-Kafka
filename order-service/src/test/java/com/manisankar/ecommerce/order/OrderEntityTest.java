package com.manisankar.ecommerce.order;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OrderEntityTest {
    @Test
    void confirmsOnlyAfterBothSagaStepsSucceed() {
        OrderEntity order = new OrderEntity(UUID.randomUUID(), UUID.randomUUID(), 1, new BigDecimal("19.99"));

        assertTrue(order.applyPayment(true, null));
        assertFalse(order.finishSaga());
        assertTrue(order.applyInventory(true, null));
        assertTrue(order.finishSaga());
        assertEquals(OrderStatus.CONFIRMED, order.getStatus());
        assertFalse(order.finishSaga());
    }

    @Test
    void cancelsAfterBothStepsCompleteWhenEitherFails() {
        OrderEntity order = new OrderEntity(UUID.randomUUID(), UUID.randomUUID(), 1, new BigDecimal("19.99"));

        assertTrue(order.applyPayment(false, "declined"));
        assertFalse(order.finishSaga());
        assertTrue(order.applyInventory(true, null));
        assertTrue(order.finishSaga());
        assertEquals(OrderStatus.CANCELLED, order.getStatus());
        assertEquals("declined", order.getFailureReason());
        assertFalse(order.applyPayment(true, null));
    }
}
