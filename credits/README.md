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

### Environment variables

| Variable | Default | In Compose |
| --- | --- | --- |
| `CONFIG_SERVER_URL` | `http://localhost:8888` | `http://config-server:8888` |
| `EUREKA_URL` | `http://localhost:8761/eureka/` | `http://discovery-server:8761/eureka/` |
| `JAVA_TOOL_OPTIONS` | none | `-XX:MaxRAMPercentage=60` |

## Dependencies

| Dependency | How it is called | Used for |
| --- | --- | --- |
| `customers` | HTTP Interface (`@GetExchange`) over a `@LoadBalanced` `RestClient` with base URL `http://customers`, resolved through Eureka. Requests version `1` of the customers API in the `API-Version` header | Fetching the customer's name (`fullName`) and validating that the customer exists |

`CustomerDto` declares only the fields this service uses; fields added to the customers response (such as `firstName` and `lastName`) are ignored.

## Endpoints

| Method | Path | Body | Response |
| --- | --- | --- | --- |
| `POST` | `/credits/simulations` | `{ "customerId": "<customer UUID>", "amount": 100000, "termMonths": 12 }` | `{ customerId, customerName, amount, termMonths, annualRate, monthlyPayment }` |

The monthly payment uses the fixed-payment formula `amount × r / (1 − (1 + r)^−n)`, with `r` the monthly rate and `n` the term in months, computed with `BigDecimal` (`DECIMAL64`) and rounded `HALF_UP` to cents.

## Errors

All errors use `ProblemDetail` (RFC 9457), following ADR-002. Failures of `customers` are translated at the client boundary (`SimulationService.fetchCustomer`).

| Situation | Status |
| --- | --- |
| Invalid request body | `400` |
| `customers` answers `404` (the referenced customer does not exist) | `422` |
| `customers` unavailable: connection refused, `5xx` answer, or no registered instances | `503` |
| `customers` answers another `4xx` (an integration bug in `credits`) | `500` |

## Tests

- `SimulationServiceTest`: the payment calculation and the error translation, including that a `400` from `customers` is not translated.
- `SimulationControllerTest`: standalone MockMvc for `200`, `400`, `422` and `503`, without a Spring context.
- `CustomersClientTest`: the client sends `API-Version: 1` and ignores response fields it does not use, against `MockRestServiceServer`.