# REST API and Postman Testing Guide

The five services expose independent HTTP APIs. This guide documents every application endpoint and provides example requests and responses for Postman.

## Start the application

From the repository root, edit `.env` with local PostgreSQL credentials, then start the services:

```powershell
docker compose up --build -d
docker compose ps
```

Wait for PostgreSQL, Kafka, and all five services to report healthy/running. The local `.env` publishes Kafka on host port `19092`; change `KAFKA_EXTERNAL_PORT` if needed. Postman talks to services on `localhost`; container-to-container Kafka uses `kafka:9092`. Host-run services default to `localhost:19092`; if you change the external port, set `KAFKA_EXTERNAL_PORT` in each IDE Run configuration to match `.env`.

All request bodies below use **Body → raw → JSON** in Postman and the `Content-Type: application/json` header. UUIDs in path examples are placeholders: substitute values returned by earlier requests.

## Product Service — `http://localhost:8081`

| Method | Path | Purpose | Success |
|---|---|---|---|
| POST | `/products` | Create product | `201 Created` |
| GET | `/products` | List products | `200 OK` |
| GET | `/products/{id}` | Get product by ID | `200 OK` |
| PUT | `/products/{id}` | Replace product name, SKU, and price | `200 OK` |
| DELETE | `/products/{id}` | Delete product | `204 No Content` |

### Create product

`POST /products`

```json
{
  "name": "Keyboard",
  "sku": "KB-100",
  "price": 49.99
}
```

Example response:

```json
{
  "id": "11111111-1111-4111-8111-111111111111",
  "name": "Keyboard",
  "sku": "KB-100",
  "price": 49.99,
  "createdAt": "2026-11-14T12:00:00Z",
  "updatedAt": "2026-11-14T12:00:00Z"
}
```

The service generates `id` and timestamps. Copy the returned `id` for inventory and order requests. `name` and `sku` must be non-empty (maximum 160 and 80 characters respectively); `price` must be at least `0.01`.

### Read, update, and delete products

- `GET /products` returns an array of product response objects (possibly `[]`).
- `GET /products/11111111-1111-4111-8111-111111111111` returns one product, or `404 Not Found`.
- `PUT /products/11111111-1111-4111-8111-111111111111` takes the same JSON body as creation and returns the updated product, or `404`.
- `DELETE /products/11111111-1111-4111-8111-111111111111` returns an empty `204 No Content`, or `404`.

## Inventory Service — `http://localhost:8084`

| Method | Path | Purpose | Success |
|---|---|---|---|
| GET | `/inventory/{productId}` | Read current stock | `200 OK` |
| PUT | `/inventory/{productId}` | Set stock quantity (creates the inventory row if absent) | `200 OK` |

### Set stock

`PUT /inventory/11111111-1111-4111-8111-111111111111`

```json
{
  "quantity": 20
}
```

Example response:

```json
{
  "productId": "11111111-1111-4111-8111-111111111111",
  "quantity": 20,
  "createdAt": "2026-11-14T12:00:00Z",
  "updatedAt": "2026-11-14T12:00:00Z"
}
```

`quantity` must be zero or greater. This endpoint sets the quantity; it does not add the supplied number to existing stock.

- `GET /inventory/{productId}` returns the same response shape, or `404 Not Found` if no inventory row exists yet.

## Order Service — `http://localhost:8082`

| Method | Path | Purpose | Success |
|---|---|---|---|
| POST | `/orders` | Create a pending order and publish `OrderCreatedEvent` | `201 Created` |
| GET | `/orders` | List orders, newest first | `200 OK` |
| GET | `/orders/{id}` | Get order and saga state | `200 OK` |
| GET | `/orders/customer/{customerId}` | List one customer's orders, newest first | `200 OK` |

### Create an order

`POST /orders`

```json
{
  "customerId": "22222222-2222-4222-8222-222222222222",
  "productId": "11111111-1111-4111-8111-111111111111",
  "quantity": 2,
  "totalAmount": 99.98
}
```

Example immediate response (the saga runs asynchronously):

```json
{
  "id": "33333333-3333-4333-8333-333333333333",
  "customerId": "22222222-2222-4222-8222-222222222222",
  "productId": "11111111-1111-4111-8111-111111111111",
  "quantity": 2,
  "totalAmount": 99.98,
  "status": "PENDING",
  "paymentStatus": "WAITING",
  "inventoryStatus": "WAITING",
  "failureReason": null,
  "createdAt": "2026-11-14T12:00:00Z",
  "updatedAt": "2026-11-14T12:00:00Z"
}
```

`customerId` and `productId` must be UUIDs, quantity must be at least 1, and total amount must be at least `0.01`. For this sample, the caller supplies `totalAmount`; the Order Service does **not** retrieve the product price or calculate the total.

Poll `GET /orders/{id}` until the status is `CONFIRMED` or `CANCELLED`. The response also shows each participant's `paymentStatus` and `inventoryStatus`. Other read endpoints return arrays of this same order shape; an empty result is `[]`. Unknown order IDs return `404 Not Found`.

## Payment Service — `http://localhost:8083`

| Method | Path | Purpose | Success |
|---|---|---|---|
| GET | `/payments/order/{orderId}` | Get payment/refund record for an order | `200 OK` |

Payment records are created from Kafka events, not through a REST write endpoint. Example response:

```json
{
  "id": "44444444-4444-4444-8444-444444444444",
  "orderId": "33333333-3333-4333-8333-333333333333",
  "amount": 99.98,
  "status": "COMPLETED",
  "failureReason": null,
  "createdAt": "2026-11-14T12:00:01Z",
  "updatedAt": "2026-11-14T12:00:01Z"
}
```

Possible payment statuses are `COMPLETED`, `FAILED`, and `REFUNDED`. A successful payment for an order later cancelled by the saga is compensated to `REFUNDED`. A missing payment record returns `404`; allow time for Kafka processing before requesting it.

## Notification Service — `http://localhost:8085`

| Method | Path | Purpose | Success |
|---|---|---|---|
| GET | `/notifications/order/{orderId}` | List recorded simulated notifications for an order | `200 OK` |

Notifications are recorded from Kafka events, not created through a REST write endpoint. Example response:

```json
[
  {
    "id": "55555555-5555-4555-8555-555555555555",
    "eventId": "66666666-6666-4666-8666-666666666666",
    "orderId": "33333333-3333-4333-8333-333333333333",
    "customerId": "22222222-2222-4222-8222-222222222222",
    "eventType": "ORDER_CONFIRMED",
    "message": "Order 33333333-3333-4333-8333-333333333333 confirmed",
    "createdAt": "2026-11-14T12:00:02Z"
  }
]
```

The result can initially be an empty array while Kafka consumers process events. The service records payment result and final order status notifications.

## Health endpoints

Each service exposes `GET /actuator/health` and returns `200 OK` when healthy:

| Service | URL |
|---|---|
| Product | `http://localhost:8081/actuator/health` |
| Order | `http://localhost:8082/actuator/health` |
| Payment | `http://localhost:8083/actuator/health` |
| Inventory | `http://localhost:8084/actuator/health` |
| Notification | `http://localhost:8085/actuator/health` |

## End-to-end Postman flow

Run these requests in order; use the actual IDs returned by Postman rather than the sample UUIDs above:

1. `POST http://localhost:8081/products` — create a product and save its response `id` as `productId`.
2. `PUT http://localhost:8084/inventory/{{productId}}` with `{"quantity":20}` — initialize stock.
3. `POST http://localhost:8082/orders` with a customer UUID, `{{productId}}`, quantity `2`, and a total amount below the payment simulation threshold. Save response `id` as `orderId`.
4. Repeat `GET http://localhost:8082/orders/{{orderId}}` until `status` is `CONFIRMED`. Kafka processing is asynchronous; do not expect the first GET to be final.
5. Inspect `GET http://localhost:8083/payments/order/{{orderId}}`, `GET http://localhost:8084/inventory/{{productId}}`, and `GET http://localhost:8085/notifications/order/{{orderId}}`.
6. Also verify `GET http://localhost:8082/orders` and `GET http://localhost:8082/orders/customer/{{customerId}}`.

To exercise inventory rejection and payment refund compensation, set stock to zero, then create an order with an amount below `PAYMENT_FAIL_ABOVE`. The order should eventually be `CANCELLED`, its payment status should become `REFUNDED`, and the stock should remain zero. To exercise simulated payment failure, set `PAYMENT_FAIL_ABOVE` to a low value in `.env`, recreate the payment service (`docker compose up -d --force-recreate payment-service`), restore stock, and submit an order whose amount exceeds the configured threshold. Restore the normal threshold when done.

## Common errors

- `400 Bad Request`: invalid JSON, malformed UUID, missing required values, blank/oversized product name or SKU, invalid price, or invalid quantity.
- `404 Not Found`: requested product, inventory row, order, or payment record does not exist.
- Duplicate product SKU: rejected by the database's unique constraint; this sample does not currently map persistence constraint errors to a dedicated HTTP error response.
- Pending order or empty payment/notification data immediately after POST: expected while asynchronous Kafka consumers process the events; poll again.
