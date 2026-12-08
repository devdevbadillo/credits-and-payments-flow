# discovery-server

Service registry for the credits-and-payments system, built on **Spring Cloud Netflix Eureka Server**. Services register themselves here and look up each other's instances to call them with client-side load balancing.

## How to run

**With Docker Compose** (recommended), from the repository root: see the [root README](../README.md).

**Standalone:**

```bash
cd discovery-server
./mvnw spring-boot:run
```

- Port: `8761`. Dashboard at `http://localhost:8761`.
- No startup dependencies.

## Configuration

Configuration is **local** (`src/main/resources/application.yaml`) on purpose: the registry sits under all internal communication, so it does not take a startup dependency on Config Server (see ADR-004).

| Property | Value | Purpose |
| --- | --- | --- |
| `server.port` | `8761` | |
| `spring.threads.virtual.enabled` | `true` | One virtual thread per request in Tomcat (and for `@Async`/`@Scheduled`). Requires Java 25 (see ADR-005) |
| `eureka.client.register-with-eureka` | `false` | The server embeds a Eureka client; without this it would try to register with itself |
| `eureka.client.fetch-registry` | `false` | Same reason: it does not need its own registry copy |
| `eureka.server.enable-self-preservation` | `false` | **Local only.** With a single local instance the renewal threshold is almost never met, so self-preservation would keep dead instances listed indefinitely. Keep it enabled in production, where it protects the registry from network problems |

## How clients interact with it

- Clients register (`POST`), renew their lease every 30 s (`PUT`) and cancel on orderly shutdown. A lease lasts 90 s.
- Instances that stop without cancelling are evicted when their lease expires (the eviction task runs every 60 s). Until then, the registry still lists them.
- Clients register **by IP** (`eureka.instance.prefer-ip-address: true`, see ADR-004). The `instanceId` still contains the container ID; it only identifies the registration.
- If the registry is down, clients still start and keep retrying registration; they re-register automatically when it comes back.

## Endpoints

| Endpoint | Returns |
| --- | --- |
| `GET /` | Dashboard |
| `GET /eureka/apps` | Full registry (hosts, IPs, ports, lease info) |

## Tests

- `DiscoveryServerSmokeTest`: starts the server on a random port (`RestTestClient`) and checks that `/eureka/apps` returns `200`.