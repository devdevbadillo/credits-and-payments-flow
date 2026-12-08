# config-server

Centralized configuration for the services of the credits-and-payments system, built on **Spring Cloud Config Server** with a Git backend. It serves the files in `config-repo/` of this repository.

## How to run

**With Docker Compose** (recommended), from the repository root: see the [root README](../README.md).

**Standalone:**

```bash
cd config-server
./mvnw spring-boot:run
```

- Port: `8888`.
- Startup dependency: the Git repository set in `CONFIG_REPO_URI` must be reachable (it is cloned on startup).

## Configuration

Configuration is local (`src/main/resources/application.yaml`).

| Property | Value | Purpose |
| --- | --- | --- |
| `server.port` | `8888` | |
| `spring.cloud.config.server.git.uri` | `${CONFIG_REPO_URI:file:///...}` | Git repository to read. In Compose it is the GitHub repository; the local default points to the monorepo on the development machine |
| `spring.cloud.config.server.git.search-paths` | `config-repo` | Folder inside the repository that holds the configuration |
| `spring.cloud.config.server.git.default-label` | `main` | Branch served when a client sends no label |
| `spring.cloud.config.server.git.clone-on-start` | `true` | Clone at startup, so a bad URI fails immediately |
| `spring.threads.virtual.enabled` | `true` | One virtual thread per request in Tomcat (and for `@Async`/`@Scheduled`). Requires Java 25 (see ADR-005) |

### Backends and traceability

- **Remote repository (Compose):** only committed **and pushed** changes are served. The `version` field of every response is the commit hash.
- **`file://` (local development):** the working folder is read directly, so uncommitted changes are served while `version` keeps showing the last commit hash. Use it only for local development.

**`config-repo/` must never contain secrets.** The repository is public.

## Configuration layout

Files are applied in layers; the most specific wins:

| File | Applies to |
| --- | --- |
| `config-repo/application.yml` | Every client (keep only what is truly shared) |
| `config-repo/{app}.yml` | One application, all profiles |
| `config-repo/{app}-{profile}.yml` | One application, one profile |

Values can contain placeholders such as `${EUREKA_URL:http://localhost:8761/eureka/}`. Config Server returns them unresolved; each client resolves them with its own environment variables.

## Endpoints

| Endpoint | Returns |
| --- | --- |
| `GET /{application}/{profile}` | All layers in precedence order, as flat properties, plus `version` (commit hash) |
| `GET /{application}-{profile}.yml` | The merged view as nested YAML |

Example: `GET http://localhost:8888/customers/default`.

## Behavior notes

- A client with a misspelled or missing `spring.application.name` only receives `application.yml`, with no error: neither the server nor the client checks that the application's own file exists.
- Clients read their configuration only at startup. After pushing a change, restart the clients that use it.

## Tests

- Smoke test with `RestTestClient` (random port) that checks layer precedence in `/credits/dev` and the `404` of `/credits`.
 