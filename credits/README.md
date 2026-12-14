# credits

Credit origination for the credits-and-payments system. Today it offers fixed-payment credit simulations.

## How to run

**With Docker Compose** (recommended), from the repository root: see the [root README](../README.md). In Compose, `credits` publishes no port: call it through the gateway (`http://localhost:8080/credits/...`).

**Standalone:**

```bash
cd credits
./mvnw spring-boot:run
```

- Port: `8090`.
- Requires `config-server` (startup dependency), `discovery-server` and at least one `customers` instance.

## Configuration

### Local (`src/main/resources/application.yaml`)

Everything needed to *reach* Config Server lives here (see ADR-004).

| Property | Value | Purpose |
| --- | --- | --- |
| `spring.application.name` | `credits` | Name used by Config Server and Eureka |
| `server.port` | `8090` | |
| `spring.config.import` | `configserver:${CONFIG_SERVER_URL:http://localhost:8888}` | Fail fast: no `optional:` prefix |
| `spring.cloud.config.fail-fast` | `true` | Required for startup retries |
| `spring.threads.virtual.enabled` | `true` | One virtual thread per request in Tomcat (and for `@Async`/`@Scheduled`). Requires Java 25 (see ADR-005) |

Startup retries use Spring Retry and `spring-boot-starter-aspectj` (Spring Cloud Config 5.0.x). Defaults: 6 attempts, 1 s initial backoff, ×1.1 multiplier.

### From Config Server

| Property | Source | Value |
| --- | --- | --- |
| `credits.simulation.annual-rate` | `config-repo/credits.yml` / `credits-dev.yml` | `0.24` (`0.40` with the `dev` profile) |
| `eureka.client.service-url.defaultZone` | `config-repo/application.yml` | `${EUREKA_URL:http://localhost:8761/eureka/}` |
| `eureka.instance.prefer-ip-address` | `config-repo/application.yml` | `true` |
| `spring.datasource.url` | `config-repo/credits.yml` | `${CREDITS_DB_URL:jdbc:postgresql://localhost:5432/credits}` |
| `spring.datasource.username` | `config-repo/credits.yml` | `credits_app` |
| `spring.datasource.password` | `config-repo/credits.yml` | `${CREDITS_DB_PASSWORD}`, no default: startup fails without it |
| `spring.datasource.hikari.maximum-pool-size` | `config-repo/credits.yml` | `5` (ADR-006) |

### Environment variables

| Variable | Default | In Compose |
| --- | --- | --- |
| `CONFIG_SERVER_URL` | `http://localhost:8888` | `http://config-server:8888` |
| `EUREKA_URL` | `http://localhost:8761/eureka/` | `http://discovery-server:8761/eureka/` |
| `JAVA_TOOL_OPTIONS` | none | `-XX:MaxRAMPercentage=60` |
| `CREDITS_DB_URL` | `jdbc:postgresql://localhost:5432/credits` | `jdbc:postgresql://postgres:5432/credits` |
| `CREDITS_DB_PASSWORD` | none | From `.env` |

## Dependencies

| Dependency | How it is called | Used for |
| --- | --- | --- |
| `customers` | HTTP Interface (`@GetExchange`) over a `@LoadBalanced` `RestClient` with base URL `http://customers`, resolved through Eureka. Requests version `1` of the customers API in the `API-Version` header | Fetching the customer's name (`fullName`) and validating that the customer exists |

| PostgreSQL | Own database `credits` with role `credits_app` (ADR-006), created by `postgres/init/02-credits.sql`; schema with Flyway (`src/main/resources/db/migration`) | Credit applications |

`CustomerDto` declares only the fields this service uses; fields added to the customers response (such as `firstName` and `lastName`) are ignored.

## Endpoints

| Method | Path | `If-Match` | Body | Response |
| --- | --- | --- | --- | --- |
| `POST` | `/credits/simulations` | | `{ "customerId": "<customer UUID>", "amount": 100000, "termMonths": 12 }` | `{ customerId, customerName, amount, termMonths, annualRate, monthlyPayment }` |
| `POST` | `/credits/applications` | | `{ "customerId": "<customer UUID>", "amount": 100000.00, "termMonths": 12 }` | `201`, the application, `Location` and `ETag` |
| `GET` | `/credits/applications/{id}` | | | The application and its `ETag` |
| `PUT` | `/credits/applications/{id}/terms` | Required | `{ "amount": 300000.00, "termMonths": 24 }` | The application and its new `ETag` |
| `POST` | `/credits/applications/{id}/approve` | Required | | The application and its new `ETag` |
| `POST` | `/credits/applications/{id}/reject` | Required | | The application and its new `ETag` |
| `POST` | `/credits/applications/{id}/cancel` | | | The application and its new `ETag` |

The monthly payment uses the fixed-payment formula `amount × r / (1 − (1 + r)^−n)`, with `r` the monthly rate and `n` the term in months, computed with `BigDecimal` (`DECIMAL64`) and rounded `HALF_UP` to cents.

### Credit applications

An application is what a customer asks for: amount and term. Rate and payment are not part of it; the binding ones come with the offer after the evaluation. The application body is `{ id, customerId, amount, termMonths, status, createdAt, updatedAt }`.

| State | Approve or reject | Change terms | Cancel |
| --- | --- | --- | --- |
| `UNDER_REVIEW` (initial) | ✅ | ✅ | ✅ |
| `APPROVED` | | | ✅ (not disbursed yet) |
| `REJECTED` (terminal) | | | |
| `CANCELLED` (terminal) | | | |

**Concurrency (optimistic locking).** Every change increases the application's version, which the API exposes as the `ETag` (version 1 travels as `"1"`). Approving, rejecting and changing terms depend on what the client read, so they require that `ETag` back in `If-Match`; the change is a single guarded `UPDATE` that applies only if the version and the state still match. Cancelling depends only on the state, so it needs no `If-Match`. Changes are never retried automatically: a retry with a fresh read would approve data nobody reviewed.

## Errors

All errors use `ProblemDetail` (RFC 9457), following ADR-002. Failures of `customers` are translated at the client boundary (`CustomerLookup`), shared by simulations and applications.

| Situation | Status |
| --- | --- |
| Invalid request body (for example, an amount with more than two decimals) | `400` |
| Application not found | `404` |
| The application's state does not allow the action (for example, approving a cancelled application) | `409` |
| `If-Match` does not match the current version, or is not a version | `412` |
| `If-Match` missing where it is required | `428` |
| `customers` answers `404` (the referenced customer does not exist) | `422` |
| `customers` unavailable: connection refused, `5xx` answer, or no registered instances | `503` |
| `customers` answers another `4xx` (an integration bug in `credits`) | `500` |

## Tests

- `SimulationServiceTest`: the payment calculation and the error translation, including that a `400` from `customers` is not translated.
- `SimulationControllerTest`: standalone MockMvc for `200`, `400`, `422` and `503`, without a Spring context.
- `CustomersClientTest`: the client sends `API-Version: 1` and ignores response fields it does not use, against `MockRestServiceServer`.
- `CreditApplicationTest`: creation and the transitions each state allows.
- `CreditApplicationServiceTest`: why a guarded update changed nothing: `404`, `409` (state checked before version) or `412`, and that no change succeeds without a changed row.
- `CreditApplicationControllerTest`: `ETag` on every response and `If-Match` handling (`428`, `412`), with standalone MockMvc.
- `JdbcCreditApplicationRepositoryTest`: the guarded updates against PostgreSQL with Testcontainers, one change after another.
