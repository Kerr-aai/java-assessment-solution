# Java Order API Assessment

## Overview
This repository is a kickoff scaffold for a 1-hour Java assessment.

## Task
Implement or refine the following endpoints:
- `POST /orders`
- `POST /orders/{orderId}/checkout` with `Idempotency-Key`
- `GET /orders/{orderId}`

## Requirements
- Core implementation: `POST /orders`, `POST /orders/{orderId}/checkout` with `Idempotency-Key`, and `GET /orders/{orderId}`
- Clear behavior and edge cases
- validation for missing or invalid fields
- invalid order IDs return a proper error
- repeated checkout with the same `Idempotency-Key` must be idempotent
- use proper HTTP status codes and response payloads
- Keep structure simple: controller → service → repository
- In-memory repository is fine
- Keep the implementation focused and production-minded (readable, testable, maintainable).

## Tech Stack
- Java 17
- Spring Boot 4.0.6
- Maven
- In-memory repository

## Run
```bash
mvn spring-boot:run
```

## Quick API Examples

Create order:
```bash
curl -X POST http://localhost:8080/orders \
  -H "Content-Type: application/json" \
  -d "{\"customerId\":\"cust-1\",\"items\":[{\"sku\":\"SKU-1\",\"quantity\":2,\"unitPrice\":100.50}]}"
```

Checkout order:
```bash
curl -X POST http://localhost:8080/orders/{orderId}/checkout \
  -H "Idempotency-Key: checkout-001"
```

Get order:
```bash
curl http://localhost:8080/orders/{orderId}
```

## What To Submit
- Your code changes.
- Short notes on tradeoffs and assumptions.
- Any important improvements you would make with more time.

## Notes
- The scaffold is intentionally basic so the project runs immediately.
- Keep changes scoped to the assessment timebox.
