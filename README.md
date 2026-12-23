# Enterprise Order Management System

Java 25 (LTS), Spring Boot 3.5, Spring Security (JWT), React 18, MySQL 8.4, Docker.

## Run
    cp .env.example .env   # then edit the values
    docker compose up --build

- App: http://localhost:3000 (log in with ADMIN_EMAIL to see the dashboard)
- API docs (Swagger UI): http://localhost:8080/swagger-ui.html

## Test
    cd backend && mvn test     # needs JDK 25 and Maven; uses in-memory H2

## Design decisions
- Stock is reserved with one conditional UPDATE, so concurrent orders cannot oversell.
- An order is one transaction: any line short of stock rolls back the whole order.
- Orders are row-locked during pay, cancel and ship, to block double processing.
- Order lines copy the product name and price, so later edits do not change history.
- Flow: CREATED → PAID → SHIPPED, or CREATED → CANCELLED (stock is returned).

## Payments
Without STRIPE_TEST_KEY a local simulator runs. With a `sk_test_` key, Stripe test mode is used. Live keys are refused.

## Known limits
No refunds, webhooks, pagination or expiry of unpaid orders. The schema is managed by Hibernate (use Flyway in production).
The payment call happens inside the database transaction; a production system would use webhooks or an outbox.
