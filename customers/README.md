# customers

Customer onboarding and lookup for the credits-and-payments system.

## How to run

**With Docker Compose** (recommended), from the repository root: see the [root README](../README.md).

**Standalone:**

```bash
cd customers
./mvnw spring-boot:run
```

- Port: `8081`.
- Requires `config-server` and `postgres` (startup dependencies) and `discovery-server` (to be found by other services).
- Standalone runs need `CUSTOMERS_DB_PASSWORD` in the environment and PostgreSQL on `localhost:5432` (for example, `docker compose up postgres`).

**The repository is still in memory** and preloaded with three customers: each instance has its own data, so **run a single instance when creating customers**. The `customers` database and its schema already exist (Flyway runs `V1__create_customers.sql` on startup); moving the repository to the database is the next step.

## Configuration

### Local (`src/main/resources/application.yaml`)

Everything needed to *reach* Config Server lives here (see ADR-004).

| Property | Value | Purpose |
| --- | --- | --- |
| `spring.application.name` | `customers` | Name used by Config Server and Eureka |
| `server.port` | `8081` | |
| `spring.config.import` | `configserver:${CONFIG_SERVER_URL:http://localhost:8888}` | Fail fast: no `optional:` prefix |
| `spring.cloud.config.fail-fast` | `true` | Required for startup retries |
| `spring.threads.virtual.enabled` | `true` | One virtual thread per request in Tomcat (and for `@Async`/`@Scheduled`). Requires Java 25 (see ADR-005) |

Startup retries use Spring Retry and `spring-boot-starter-aspectj` (Spring Cloud Config 5.0.x). Defaults: 6 attempts, 1 s initial backoff, ×1.1 multiplier.

### From Config Server

| Property | Source | Value |
| --- | --- | --- |
| `customers.onboarding.minimum-age` | `config-repo/customers.yml` | `18` |
| `spring.datasource.url` | `config-repo/customers.yml` | `${CUSTOMERS_DB_URL:jdbc:postgresql://localhost:5432/customers}` |
| `spring.datasource.username` | `config-repo/customers.yml` | `customers_app` |
| `spring.datasource.password` | `config-repo/customers.yml` | `${CUSTOMERS_DB_PASSWORD}` (no default: environment only) |
| `spring.datasource.hikari.maximum-pool-size` | `config-repo/customers.yml` | `5` |
| `eureka.client.service-url.defaultZone` | `config-repo/application.yml` | `${EUREKA_URL:http://localhost:8761/eureka/}` |
| `eureka.instance.prefer-ip-address` | `config-repo/application.yml` | `true` |

`customers.onboarding.minimum-age` is required and validated at startup: without it, the service does not start.

### Environment variables

| Variable | Default | In Compose |
| --- | --- | --- |
| `CONFIG_SERVER_URL` | `http://localhost:8888` | `http://config-server:8888` |
| `EUREKA_URL` | `http://localhost:8761/eureka/` | `http://discovery-server:8761/eureka/` |
| `CUSTOMERS_DB_URL` | `jdbc:postgresql://localhost:5432/customers` | `jdbc:postgresql://postgres:5432/customers` |
| `CUSTOMERS_DB_PASSWORD` | none (required) | From `.env` |
| `JAVA_TOOL_OPTIONS` | none | `-XX:MaxRAMPercentage=60` |

## Endpoints

| Method | Path | Body | Description |
| --- | --- | --- | --- |
| `POST` | `/customers` | `{ "fullName": "...", "birthDate": "YYYY-MM-DD" }` | Registers a customer |
| `GET` | `/customers/{id}` | | Returns `{ id, fullName, birthDate }` |

Every response includes the `X-Instance` header with the port of the instance that served it.

## Errors

All errors use `ProblemDetail` (RFC 9457), following ADR-002.

| Situation | Status |
| --- | --- |
| Customer not found | `404` |
| Customer below the minimum age | `422` |