# spring-boot-api

An inventory API built with Spring Boot 3, Spring Data JDBC and PostgreSQL. An item has a unique SKU, a name and a quantity.

Flyway migrations live in `src/main/resources/db/migration` and run when the application starts.

## Endpoints

- `GET /health`: JSON report with `database` and `migrations` checks. Returns 200 when both pass, 503 otherwise. An optional `nonce` query parameter (1 to 64 characters from `A-Z a-z 0-9 _ -`) is written to the `health_probe` table, read back and returned.
- `GET /items`: all items.
- `GET /items/{id}`: one item.
- `POST /items`: creates an item from `{"sku": "...", "name": "...", "quantity": 0}`.

## Environment variables

- `DATABASE_URL`: PostgreSQL URL, `postgres://user:password@host:port/database`. When unset, the app connects to `localhost:5432`.
- `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`: standard Spring JDBC settings. When `SPRING_DATASOURCE_URL` is set, they take precedence over `DATABASE_URL`.
- `PORT`: HTTP port, 8080 by default.
