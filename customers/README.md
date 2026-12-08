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
- Requires `config-server` (startup dependency) and `discovery-server` (to be found by other services).

**Persistence is in memory** and preloaded with three customers. Each instance has its own data, so **run a single instance when creating customers** until a shared database is introduced.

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
| `eureka.client.service-url.defaultZone` | `config-repo/application.yml` | `${EUREKA_URL:http://localhost:8761/eureka/}` |
| `eureka.instance.prefer-ip-address` | `config-repo/application.yml` | `true` |

`customers.onboarding.minimum-age` is required and validated at startup: without it, the service does not start.

### Environment variables

| Variable | Default | In Compose |
| --- | --- | --- |
| `CONFIG_SERVER_URL` | `http://localhost:8888` | `http://config-server:8888` |
| `EUREKA_URL` | `http://localhost:8761/eureka/` | `http://discovery-server:8761/eureka/` |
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