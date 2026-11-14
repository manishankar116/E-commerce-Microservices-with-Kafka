package com.manisankar.ecommerce.payment;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/payments")
class PaymentController {
    private final PaymentService service;

    PaymentController(PaymentService service) {
        this.service = service;
    }

    @GetMapping("/order/{orderId}")
    PaymentResponse getByOrder(@PathVariable UUID orderId) {
        return PaymentResponse.from(service.getByOrder(orderId));
    }
}

record PaymentResponse(UUID id, UUID orderId, BigDecimal amount, PaymentStatus status,
                       String failureReason, Instant createdAt, Instant updatedAt) {
    static PaymentResponse from(PaymentTransaction transaction) {
        return new PaymentResponse(transaction.getId(), transaction.getOrderId(), transaction.getAmount(),
                transaction.getStatus(), transaction.getFailureReason(), transaction.getCreatedAt(),
                transaction.getUpdatedAt());
    }
}
