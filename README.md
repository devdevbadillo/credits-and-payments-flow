# credits-and-payments-flow

Practice system for a fictional credit and payments fintech, built to study cloud native Java: Java 25 with virtual threads, Spring Boot 4, Spring Cloud (Config Server, Eureka, Gateway), containers and, later, Kafka, Redis and Kubernetes.

It is a monorepo with an independent Maven build per service (see ADR-001). Architecture decisions are recorded as ADRs; each service documents its own configuration, endpoints and errors in its `README`.

## Services

| Service | Port | Role | README |
| --- | --- | --- | --- |
| `config-server` | 8888 | Centralized configuration, served from `config-repo/` in this repository | [config-server](config-server/README.md) |
| `discovery-server` | 8761 | Service registry (Eureka) | [discovery-server](discovery-server/README.md) |
| `gateway` | 8080 | Single entry point for external clients | [gateway](gateway/README.md) |
| `customers` | 8081 | Customer onboarding and lookup | [customers](customers/README.md) |
| `credits` | 8090 | Credit simulation | [credits](credits/README.md) |
| `postgres` | 5432 | PostgreSQL 18, one database and one role per service (see ADR-006) | [postgres/init](postgres/init) |

## Run the whole system with Docker Compose

Requires Docker with Compose v2. From the repository root, create your local `.env` once (it is ignored by Git) and set your own passwords:

```bash
cp .env.example .env
docker compose up --build
```

- Images are built from source: each Dockerfile compiles the service with Maven inside Docker, so no local JDK is needed.
- Maven dependencies are shared across builds through a BuildKit cache mount, so only the first build downloads them.
- Startup order does not matter: clients retry fetching their configuration and the platform restarts them a limited number of times (see ADR-004). On a cold start it is normal to see `customers` or `credits` fail once and restart.

Published ports:

| Port | What |
| --- | --- |
| `8080` | Gateway: the only entry point for API calls |
| `8761` | Eureka dashboard |
| `8888` | Config Server (to inspect served configuration) |
| `5432` | PostgreSQL (to connect from the IDE or a SQL client) |

Try it. There is no seed data: first register a customer and take the `id` (a UUID) from the response, then simulate a credit for it:

```bash
curl -X POST http://localhost:8080/customers \
  -H "Content-Type: application/json" \
  -d '{"fullName": "Ana López", "birthDate": "1990-05-12"}'

curl -X POST http://localhost:8080/credits/simulations \
  -H "Content-Type: application/json" \
  -d '{"customerId": "<id from the previous response>", "amount": 100000, "termMonths": 12}'
```

## Configuration

- Config Server reads `config-repo/` from the **remote** Git repository (`CONFIG_REPO_URI`). Changes are only served after they are committed and pushed; running services pick them up after a restart.
- **`config-repo/` must never contain secrets.** This repository is public.
- Inside Compose, services find each other by service name through these environment variables:

| Variable | Used by | Value in Compose |
| --- | --- | --- |
| `CONFIG_REPO_URI` | `config-server` | `https://github.com/devdevbadillo/credits-and-payments-flow.git` |
| `CONFIG_SERVER_URL` | `customers`, `credits` | `http://config-server:8888` |
| `EUREKA_URL` | `customers`, `credits`, `gateway` | `http://discovery-server:8761/eureka/` |
| `JAVA_TOOL_OPTIONS` | all services | `-XX:MaxRAMPercentage=60` (with `mem_limit: 512m`) |
| `POSTGRES_PASSWORD` | `postgres` | From `.env` (superuser) |
| `CUSTOMERS_DB_PASSWORD` | `postgres`, `customers` | From `.env` |
| `CUSTOMERS_DB_URL` | `customers` | `jdbc:postgresql://postgres:5432/customers` |

Outside containers, every one of these falls back to a `localhost` default, so services can also run from the IDE. Passwords are the exception: they have no default and must be set in the environment.

## Database

- One PostgreSQL instance with **one database and one role per service**. A service's role can only connect to its own database (`REVOKE CONNECT ... FROM PUBLIC`), has a connection limit and a `statement_timeout` (see ADR-006).
- Databases and roles are created by the scripts in `postgres/init/`. The postgres image runs them **only when its data volume is empty**: after editing them, recreate the volume with `docker compose down -v` (this deletes all local data).
- Each service owns its schema and evolves it with Flyway migrations in `src/main/resources/db/migration`.

## Runtime

- **Java 25** (LTS) in every service and Docker image (`eclipse-temurin:25-jdk` to build, `eclipse-temurin:25-jre` to run). Running a service outside Docker requires a local JDK 25.
- **Virtual threads are enabled in every service** (`spring.threads.virtual.enabled: true` in each service's local configuration). Java 25 is required for this: since Java 24, blocking inside `synchronized` no longer pins the virtual thread to its carrier (see ADR-005).
- Pinning is not fully gone: class initialization and native code still pin. The JFR event `jdk.VirtualThreadPinned` detects it.

## API versioning

- APIs are versioned with the `API-Version` header, using Spring's built-in support. A request without the header is served as version `1` (see ADR-007).
- Only incompatible changes get a new version. Endpoints that did not change serve every version (`version = "1+"`).
- Contract and schema changes follow expand/contract: migrations only add, and a new version is announced only when every instance knows it.

## Architecture decision records

| ADR | Decision |
| --- | --- |
| ADR-001 | Monorepo with independent Maven builds per service |
| ADR-002 | Error contract between services |
| ADR-003 | Spring Cloud Gateway Server WebMVC as the entry point |
| ADR-004 | Configuration and startup strategy in containers |
| ADR-005 | Java 25 and virtual threads in every service |
| ADR-006 | Database per service and cross-service data conventions |
| ADR-007 | API versioning and contract evolution |