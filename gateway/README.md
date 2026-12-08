# gateway

Single entry point for external clients (north-south traffic) of the credits-and-payments system. It routes each request to a service registered in Eureka. Service-to-service calls (east-west traffic, e.g. `credits` → `customers`) do not go through the gateway.

Built on **Spring Cloud Gateway Server WebMVC** (servlet stack). See ADR-003 for why this flavor was chosen over WebFlux.

## How to run

**With Docker Compose** (recommended), from the repository root: see the [root README](../README.md). In Compose, the gateway is the only service whose API port (`8080`) is published.

**Standalone:**

```bash
cd gateway
./mvnw spring-boot:run
```

- Port: `8080`.
- `discovery-server` must be running for routing to work. The gateway **starts without it**, but every routed request fails until Eureka is back (see [Errors](#errors)).

## Configuration

Configuration is **local** (`src/main/resources/application.yaml`). The gateway does **not** use Config Server on purpose: it sits in front of every request, so any startup dependency it has becomes a startup dependency of the whole system (see ADR-004).

| Property | Value | Purpose |
| --- | --- | --- |
| `server.port` | `8080` | Public entry point |
| `spring.application.name` | `gateway` | Name registered in Eureka |
| `eureka.client.service-url.defaultZone` | `${EUREKA_URL:http://localhost:8761/eureka/}` | Eureka location. Declared here because the gateway does not receive the shared `config-repo/application.yml` |
| `eureka.instance.prefer-ip-address` | `true` | Register by IP, like every other service |
| `spring.cloud.gateway.server.webmvc.routes` | see [Routes](#routes) | Route definitions |
| `spring.threads.virtual.enabled` | `true` | One virtual thread per request in Tomcat. Requires Java 25 (see ADR-005) |

### Environment variables

| Variable | Default | In Compose |
| --- | --- | --- |
| `EUREKA_URL` | `http://localhost:8761/eureka/` | `http://discovery-server:8761/eureka/` |
| `JAVA_TOOL_OPTIONS` | none | `-XX:MaxRAMPercentage=60` |

## Dependencies

| Dependency | Needed for | Startup dependency? |
| --- | --- | --- |
| `discovery-server` | Resolving `lb://` destinations | No |
| `customers`, `credits` | Serving routed requests | No |

## Routes

| Route id | Predicate | Destination | Path rewriting |
| --- | --- | --- | --- |
| `customers` | `Path=/customers/**` | `lb://customers` | None, forwarded as is |
| `credits` | `Path=/credits/**` | `lb://credits` | None, forwarded as is |

Routes are defined by their predicate in `application.yml`, not by what Eureka knows. A path with a route always matches it, even if the destination service has no instances.

## Errors

Behavior observed in failure tests (Nov 2026):

| Situation | Status | Body |
| --- | --- | --- |
| No route matches the path (e.g. `/nope`) | `404` | Spring Boot default error body |
| Route matches, destination has no registered instances (service stopped or Eureka down) | `500` | Spring Boot default error body |
| Route matches, instance is listed in Eureka but dead (connection refused) | `500` | Spring Boot default error body |
| Destination service responds with an error | Passed through unchanged | Whatever the service returned (e.g. `503` `ProblemDetail` from `credits`) |

**Known gap:** ADR-002 expects `503` with a `ProblemDetail` body when a dependency is unavailable. The gateway does not follow it yet: in the no-instances case it internally raises `503 Unable to find instance for <service>`, but nothing translates that exception into a response, so the client gets a `500`. This will be fixed together with the gateway's resilience layer (retries and circuit breaker).

The gateway only logs its own failures. If a routed service fails internally, the stack trace stays in that service's log.

## Tests

- `GatewaySmokeTest`: starts the full application on a random port (`RestTestClient`) and checks that a path without a route returns `404`. It does not need Eureka to pass; if Eureka is down, the Eureka client logs connection errors that do not fail the test.