package com.manisankar.ecommerce.inventory;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/inventory")
class InventoryController {
    private final InventoryService service;

    InventoryController(InventoryService service) {
        this.service = service;
    }

    @GetMapping("/{productId}")
    InventoryResponse get(@PathVariable UUID productId) {
        return InventoryResponse.from(service.get(productId));
    }

    @PutMapping("/{productId}")
    InventoryResponse set(@PathVariable UUID productId, @Valid @RequestBody SetInventoryRequest request) {
        return InventoryResponse.from(service.setQuantity(productId, request.quantity()));
    }
}

record SetInventoryRequest(@Min(0) int quantity) {
}

record InventoryResponse(UUID productId, int quantity, Instant createdAt, Instant updatedAt) {
    static InventoryResponse from(InventoryItem item) {
        return new InventoryResponse(item.getProductId(), item.getQuantity(), item.getCreatedAt(), item.getUpdatedAt());
    }
}
