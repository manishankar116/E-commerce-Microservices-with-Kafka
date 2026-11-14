package com.manisankar.ecommerce.notification;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

interface NotificationRepository extends JpaRepository<NotificationLog, UUID> {
    boolean existsByEventId(UUID eventId);
    List<NotificationLog> findByOrderIdOrderByCreatedAtDesc(UUID orderId);
}
