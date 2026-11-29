# E-Commerce Microservices with Spring Boot and Kafka

This repository contains five independent Spring Boot applications: Product, Order, Payment, Inventory, and Notification. `common-events` is a small shared library of versioned Kafka event contracts and Kafka infrastructure; it is not an application or a shared database.

## Run and debug locally

The five services are separate Spring Boot applications. To run them directly from IntelliJ IDEA, configure local PostgreSQL and Kafka, then start each service's `*Application` main class from the Run or Debug gutter. See [Run services from the IDE](docs/LOCAL-IDE-RUN.md) for database setup, service ports, environment variables, and a suggested startup order. This workflow does not use Docker to run the application services.

Requirements for the direct-run workflow: Java 25/Maven 3.9+, PostgreSQL reachable at `localhost:5432`, and Kafka reachable at `localhost:19092` (the host port configured in the local `.env`). PostgreSQL and Kafka must be running regardless of how you start the Spring Boot applications.

## Run the full stack with Docker Compose

Docker Compose remains available if you want to run the services and their infrastructure together:

```shell
docker compose up --build
```

Services are available on ports 8081-8085. Kafka is published on host port 9092; set `KAFKA_EXTERNAL_PORT` if that port is already in use. Set `POSTGRES_USER`, `POSTGRES_PASSWORD`, or `PAYMENT_FAIL_ABOVE` in the environment to override local defaults. The default simulated payment processor declines amounts greater than `$1,000,000.00` (change `PAYMENT_FAIL_ABOVE` to exercise this branch).

Compose reads the root `.env` file automatically. Replace the `CHANGE_ME` PostgreSQL values before starting the stack. `.env` is ignored by Git and should not be committed. Kafka is configured without authentication for local development; do not expose this setup to untrusted networks.

Example flow:

1. `POST /products` with `{"name":"Keyboard","sku":"KB-1","price":49.99}`.
2. `PUT /inventory/{productId}` with `{"quantity":20}`.
3. `POST /orders` with `{"customerId":"<uuid>","productId":"<uuid>","quantity":2,"totalAmount":99.98}`.
4. Poll `GET /orders/{orderId}` until its status is `CONFIRMED` or `CANCELLED`. The independent payment and inventory steps are asynchronous.
5. Inspect `GET /payments/order/{orderId}`, `GET /inventory/{productId}`, and `GET /notifications/order/{orderId}`.

Product API: `POST/GET /products`, `GET/PUT/DELETE /products/{id}`. Order API: `POST/GET /orders`, `GET /orders/{id}`, `GET /orders/customer/{customerId}`. Inventory API: `GET /inventory/{productId}`, `PUT /inventory/{productId}`. Payment and notification read APIs are described above. All identifiers are UUIDs; request validation errors are returned as HTTP 400 and missing resources as 404.

For all endpoints, Postman-ready JSON request/response examples, and a complete API test sequence, see [REST API and Postman Testing Guide](docs/API-TESTING.md).

## Choreographed order saga

The Order Service persists an order as `PENDING` and emits `OrderCreatedEvent`. Payment and Inventory have separate consumer groups, so each receives that event independently. Payment records an idempotent transaction and emits `PaymentCompleted` or `PaymentFailed`; Inventory locks the product stock row, reserves quantity, records the reservation, and emits `InventoryReserved` or `InventoryRejected`. Order Service records each result and finishes the saga only after both responses arrive. Both successful results emit `OrderConfirmed`; otherwise it emits `OrderCancelled`. Payment refunds a completed payment and Inventory releases a reservation on cancellation. These compensations are idempotent. Notification independently consumes payment results and final order status events, recording simulated notifications.

This is choreography: services react to domain events and no central coordinator invokes each step. An orchestration design would put the transition logic in a dedicated coordinator that commands each participant. Choreography avoids a central runtime dependency here but makes the state transitions and compensation contracts explicit across services.

## Kafka behavior

The broker exposes separate listeners for Docker and host applications: containers connect to `kafka:9092`, while services started from the IDE connect to `localhost:19092` by default to match the local `.env`. If you change `KAFKA_EXTERNAL_PORT` in `.env`, set the same variable in each IDE Run configuration. This prevents the broker from advertising a Docker-only hostname to host-run clients.

The seven business topics are created with three partitions and replication factor one. Producers serialize strongly typed records as JSON using `KafkaTemplate`; consumers decode the JSON into event DTOs with Jackson. Every event is keyed by `orderId`, so records for a given order stay ordered in one partition. Partitions allow parallel processing across different orders; within one consumer group each partition is assigned to at most one consumer. Payment, Inventory, Order, and Notification use distinct group IDs as needed to independently observe the same topic.

Listeners use record acknowledgment: the offset advances only after processing returns successfully. Auto-commit is disabled. `DefaultErrorHandler` retries a failed record three times with a one-second fixed backoff and then publishes it to a matching `*-dlt` topic; DLTs are also provisioned with three partitions. Review DLT records and correct/replay them operationally rather than discarding them. Producer idempotence is enabled. Consumers also use unique order/event constraints and persisted processing state to tolerate redelivery.

## Persistence and local-development limits

Each service owns its database and tables; there are no cross-service foreign keys or JPA entity sharing. Hibernate `update` is convenient for this sample; production deployments should use versioned Flyway/Liquibase migrations, secrets management, authentication/authorization, TLS/SASL for Kafka, resource limits, and observability.

The sample demonstrates idempotent consumers and Kafka retries but does not implement a transactional outbox/inbox relay. A process crash between a database commit and Kafka publish can still require operational reconciliation; use an outbox (and inbox/deduplication strategy) when that delivery guarantee is required. Kafka is intentionally configured as a single broker with plaintext for local use, not as a highly available production cluster.

Build and run tests:

```shell
mvn test
```
