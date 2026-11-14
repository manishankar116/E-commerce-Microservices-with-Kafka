package com.manisankar.ecommerce.order;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

interface OrderRepository extends JpaRepository<OrderEntity, UUID> {
    List<OrderEntity> findByCustomerIdOrderByCreatedAtDesc(UUID customerId);
    List<OrderEntity> findAllByOrderByCreatedAtDesc();
}
