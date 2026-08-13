# Inventory Management REST API

A full-stack inventory management system built with **Java 17 + Spring Boot 3**. It exposes a
complete REST API for products, categories and suppliers, tracks every stock movement
(in / out / adjustment), raises **low-stock alerts**, and ships with an interactive web
dashboard.

## Tech Stack

| Layer      | Technology                                                      |
|------------|-----------------------------------------------------------------|
| Backend    | Java 17, Spring Boot 3.3, Spring Data JPA, Spring Validation    |
| Database   | H2 (in-memory, file mode supported via config)                  |
| API Docs   | Swagger UI (springdoc-openapi)                                  |
| Frontend   | Vanilla HTML/CSS/JS dashboard served by the app                 |
| Build      | Maven                                                           |
| Tests      | JUnit 5 + Spring MockMvc (6 integration tests)                  |

## Features

- **Products** – CRUD with unique SKUs, filtering by name / category / low-stock status
- **Categories & Suppliers** – full CRUD with duplicate-name protection
- **Stock movements** – `stock-in`, `stock-out`, `adjust` with a full transaction history per product
- **Business rules** – stock-out beyond available quantity is rejected (`400`); duplicate SKU/name is rejected (`409`)
- **Low-stock alerts** – any product at or below its reorder level is flagged
- **Dashboard** – live stats (units on hand, inventory value, low-stock count, recent transactions)
- **Swagger UI** – interactive API documentation at `/swagger-ui.html`

## API Overview

| Method | Endpoint                        | Description                              |
|--------|---------------------------------|------------------------------------------|
| GET    | `/api/products`                 | List products (filters: name, categoryId, lowStock) |
| POST   | `/api/products`                 | Create a product                          |
| GET    | `/api/products/{id}`            | Get a product                             |
| PUT    | `/api/products/{id}`            | Update a product                          |
| DELETE | `/api/products/{id}`            | Delete a product                          |
| POST   | `/api/products/{id}/stock-in`   | Add stock                                 |
| POST   | `/api/products/{id}/stock-out`  | Remove stock                              |
| POST   | `/api/products/{id}/adjust`     | Set exact stock quantity                  |
| GET    | `/api/products/{id}/transactions` | Stock movement history                  |
| ...    | `/api/categories`, `/api/suppliers` | Full CRUD                            |
| GET    | `/api/dashboard/stats`          | Inventory summary statistics              |

Example request:

```json
POST /api/products/1/stock-out
{
  "quantity": 20,
  "reason": "sold to customer #1042"
}
```

## Running the Application

```bash
mvn clean package
mvn spring-boot:run
```

Then open:

- Web dashboard: <http://localhost:8081>
- Swagger UI: <http://localhost:8081/swagger-ui.html>
- H2 console: <http://localhost:8081/h2-console> (`jdbc:h2:mem:inventorydb`, user `sa`)

The app seeds 10 sample products, 4 categories and 4 suppliers on first startup.

## Running the Tests

```bash
mvn test
```

## Project Structure

```
src/main/java/com/example/inventory
├── controller/     # REST endpoints
├── service/        # business logic
├── repository/     # Spring Data JPA repositories
├── model/          # entities + enums
├── dto/            # validation request records
├── exception/      # error handling
└── config/         # OpenAPI + data seeder
src/main/resources/static   # web dashboard (HTML/CSS/JS)
```

## Future Improvements

- Switch to PostgreSQL/MySQL via `application.properties`
- Add JWT-based authentication
- Add Pagination for products
- Export transactions to CSV/PDF