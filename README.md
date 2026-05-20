# Customer Order System - Take-Home Exercise

A robust, dockerized microservice architecture built with Java 21 and Spring Boot 3.x. The system manages customer orders and coordinates lifecycle state validations against an external product catalog service.

## What We Built & What We Cut

### What We Built

- **Full Idempotency Protection Framework**: Implemented using a server-side persistence cache and request payload hashing to securely handle duplicate operations and enforce rigid 409 Conflict constraints.
- **Strict In-Memory State Machine Validation**: Modeled the order lifecycle logic to block invalid state jumps or content adjustments dynamically on patch sequences.
- **Synchronous WebClient Connectivity**: Configured direct inter-service catalog checks with explicit circuit-breaking timeouts.
- **Wrapped Response Paging Layer**: Delivers custom aggregated structures matching items, total, limit, and offset objects.

### What We Cut (Scope Tradeoffs)

- **Richer Catalog Administration APIs**: The catalog-service contains no complex dynamic write operations, keeping resource tracking intentionally locked to pre-seeded dataset lookups.
- **Asynchronous Message Brokering**: Used direct synchronous HTTP channels instead of message queues (like RabbitMQ) to match the expected 4-5 hours focus frame of the challenge.
- **Granular Database Migrations**: Relied on automated Spring Boot Hibernate DDL creation instead of adding heavy migration tools like Flyway or Liquibase.

## Architectural Decisions & Tradeoffs

### 1. State Machine & Transitions

The order lifecycle (`DRAFT -> PREVIEW -> SUBMITTED -> CONFIRMED`) is explicitly enforced inside the service layer using Java switch expressions.

- **Validation Placement**: Business rules live entirely in the service layer to keep the domain entities pure. This guarantees that no invalid transitions can ever be saved via JPA flushing.
- **Freeze Rules**: Content modification locks (freezing payloads when `SUBMITTED` or `CONFIRMED`) are evaluated at the very beginning of the update flow to fail-fast before hitting database resources.

### 2. PATCH Partial-Update Semantics

Partial updates follow the JSON Merge Patch approach. By using optional fields inside a dedicated `OrderPatchDto`, fields missing from the payload are skipped, while present values are updated. Sub-resources like lists of `orderItems` or embedded `paymentMethod` payloads are fully replaced if provided, ensuring clean and deterministic mutation boundaries.

### 3. Idempotency Design

Idempotence guarantees are implemented via a dedicated persistence table (`idempotent_requests`) that logs the request key alongside a hash value of the context body (`dto.hashCode()`) and the archived response string.

- **Replay Recognition**: Replayed requests fetch execution states directly from the database cache, skipping internal mapping pipelines and external HTTP lookups entirely.
- **Conflict Safeguard**: If a matching key is submitted with a modified body payload, it is rejected immediately with an HTTP 409 Conflict status to satisfy the strict api constraints.

### 4. Inter-Service Communication & Unavailability

The order-service communicates with the catalog-service synchronously via a non-blocking `WebClient` instance configured with a rigid 3-second timeout restriction.

- **Unavailability Handling**: If the catalog service drops or experiences service degradation, connections abort safely and return an HTTP 503 Service Unavailable response code to prevent thread starvation on open order requests.

## How to Run the Infrastructure

The entire microservice network is structured to compile, configure, and boot cleanly with a single setup command.

### Launching via Docker Compose

From the root directory containing the configuration files, execute the following command in your terminal:

```bash
docker compose up --build
```

### Port Mappings & Reachable Interfaces

Once the stack transitions into a healthy execution state, the following interfaces are active:

- **Customer Order Service**: `http://localhost:8080/customer-orders`
- **Product Catalog Service**: `http://localhost:8081/product-offerings`
- **PostgreSQL Database Engine**: `localhost:5432`

> **Note:** The system leverages Docker's internal DNS bridge network, allowing containers to locate each other automatically using service names instead of relying on hardcoded host bindings.

## Documentation & API Testing

The system exposes REST controllers to interact with the customer orders and product catalog. Below is a brief overview and example `curl` commands to easily test the primary endpoints.

### Controllers

- **`CustomerOrderController`** (`/customer-orders`): Manages the full lifecycle of customer orders. Handles creating, reading, updating via JSON Merge Patch, and listing orders with pagination.
- **`ProductCatalogController`** (`/product-offerings`): Provides read-only endpoints to fetch available products and validate items during order creation.

### Example `curl` Commands

**1. Create a new Customer Order (DRAFT)**

```bash
curl -X POST http://localhost:8080/customer-orders \
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: req-12345" \
  -d '{
    "customerId": "cust-001",
    "orderItems": [
      { "productId": "prod-1", "quantity": 2 }
    ]
  }'
```

**2. Get an Order by ID**

```bash
curl -X GET http://localhost:8080/customer-orders/1
```

**3. Update an Order State (PATCH)**

```bash
curl -X PATCH http://localhost:8080/customer-orders/1 \
  -H "Content-Type: application/merge-patch+json" \
  -d '{
    "state": "PREVIEW"
  }'
```

**4. List all Customer Orders (Paginated)**

```bash
curl -X GET "http://localhost:8080/customer-orders?limit=10&offset=0"
```
