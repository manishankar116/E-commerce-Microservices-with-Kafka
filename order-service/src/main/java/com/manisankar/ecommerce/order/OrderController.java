package com.manisankar.ecommerce.order;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/orders")
class OrderController {
    private final OrderService service;

    OrderController(OrderService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    OrderResponse create(@Valid @RequestBody CreateOrderRequest request) {
        return OrderResponse.from(service.create(request));
    }

    @GetMapping("/{id}")
    OrderResponse get(@PathVariable UUID id) {
        return OrderResponse.from(service.get(id));
    }

    @GetMapping
    List<OrderResponse> getAll() {
        return service.getAll().stream().map(OrderResponse::from).toList();
    }

    @GetMapping("/customer/{customerId}")
    List<OrderResponse> getByCustomer(@PathVariable UUID customerId) {
        return service.getByCustomer(customerId).stream().map(OrderResponse::from).toList();
    }
}

record CreateOrderRequest(@NotNull UUID customerId, @NotNull UUID productId, @Min(1) int quantity,
                          @NotNull @DecimalMin(value = "0.01") BigDecimal totalAmount) {
}

record OrderResponse(UUID id, UUID customerId, UUID productId, int quantity, BigDecimal totalAmount,
                     OrderStatus status, StepStatus paymentStatus, StepStatus inventoryStatus,
                     String failureReason, Instant createdAt, Instant updatedAt) {
    static OrderResponse from(OrderEntity order) {
        return new OrderResponse(order.getId(), order.getCustomerId(), order.getProductId(), order.getQuantity(),
                order.getTotalAmount(), order.getStatus(), order.getPaymentStatus(), order.getInventoryStatus(),
                order.getFailureReason(), order.getCreatedAt(), order.getUpdatedAt());
    }
}
