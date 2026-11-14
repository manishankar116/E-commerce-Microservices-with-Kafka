package com.manisankar.ecommerce.payment;

import com.manisankar.ecommerce.events.OrderCancelledEvent;
import com.manisankar.ecommerce.events.OrderCreatedEvent;
import com.manisankar.ecommerce.events.PaymentCompletedEvent;
import com.manisankar.ecommerce.events.PaymentFailedEvent;
import com.manisankar.ecommerce.messaging.Topics;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
class PaymentService {
    private final PaymentRepository payments;
    private final KafkaTemplate<String, Object> kafka;
    private final BigDecimal failAbove;

    PaymentService(PaymentRepository payments, KafkaTemplate<String, Object> kafka,
                   @Value("${payment.simulation.fail-above:1000000.00}") BigDecimal failAbove) {
        this.payments = payments;
        this.kafka = kafka;
        this.failAbove = failAbove;
    }

    @Transactional
    void process(OrderCreatedEvent event) {
        PaymentTransaction transaction = payments.findByOrderId(event.orderId()).orElseGet(() -> {
            boolean accepted = event.totalAmount().compareTo(failAbove) <= 0;
            String reason = accepted ? null : "Payment declined by simulated processor";
            return payments.save(new PaymentTransaction(event.orderId(), event.totalAmount(),
                    accepted ? PaymentStatus.COMPLETED : PaymentStatus.FAILED, reason));
        });
        if (transaction.getStatus() == PaymentStatus.FAILED) {
            publish(Topics.PAYMENT_FAILED, event.orderId(), new PaymentFailedEvent(UUID.randomUUID(),
                    event.orderId(), event.customerId(), transaction.getFailureReason(), Instant.now(), 1));
        } else {
            publish(Topics.PAYMENT_COMPLETED, event.orderId(), new PaymentCompletedEvent(UUID.randomUUID(),
                    event.orderId(), event.customerId(), transaction.getId(), transaction.getAmount(), transaction.getStatus().name(),
                    Instant.now(), 1));
        }
    }

    @Transactional
    void compensate(OrderCancelledEvent event) {
        payments.findByOrderId(event.orderId()).ifPresent(transaction -> {
            if (transaction.getStatus() == PaymentStatus.COMPLETED) {
                transaction.refund();
            }
        });
    }

    @Transactional(readOnly = true)
    PaymentTransaction getByOrder(UUID orderId) {
        return payments.findByOrderId(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));
    }

    private void publish(String topic, UUID orderId, Object event) {
        try {
            kafka.send(topic, orderId.toString(), event).get(10, TimeUnit.SECONDS);
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to publish " + topic + " for order " + orderId, exception);
        }
    }
}
