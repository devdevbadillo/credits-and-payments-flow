# customers

Borrower onboarding and lookup. Other services (such as `credits`) find it through Eureka under the name `customers`.

## Running locally

| Item | Value |
| --- | --- |
| Port | `8081` (override with `--server.port`) |
| Requires | `config-server` (8888) running; `discovery-server` (8761) to be discoverable |
| Configuration | `config-repo/customers.yml` |

The service fails fast on startup if the Config Server is unreachable or if a required property is missing.

## Configuration

| Property | Description | Required |
| --- | --- | --- |
| `customers.onboarding.minimum-age` | Minimum age, in years, to onboard a customer | Yes |

## Endpoints

### `POST /customers`

Onboards a customer.

```json
{ "fullName": "Mario Ruiz", "birthDate": "2000-01-15" }
```

Returns `201 Created` with the customer and a `Location` header:

```json
{ "id": 4, "fullName": "Mario Ruiz", "birthDate": "2000-01-15" }
```

### `GET /customers/{id}`

Returns `200 OK` with the customer.

Every response includes the `X-Instance` header with the port of the instance that served it.

## Errors

Error responses follow RFC 9457 (`ProblemDetail`). See ADR-002 for the cross-service rules.

| Status | When | `detail` example |
| --- | --- | --- |
| `400 Bad Request` | Missing or invalid fields (`fullName` blank, `birthDate` missing or not in the past) | Validation message |
| `404 Not Found` | `GET /customers/{id}` with an id that does not exist | `Customer 99 not found` |
| `422 Unprocessable Content` | The customer is younger than `minimum-age` | `Customer is 16 years old; minimum age is 18` |

## Known limitations

- Data is kept in memory and seeded with three customers (ids 1 to 3). Each instance has its own data: a customer created in one instance does not exist in the others. Run a single instance when creating customers until the database migration.

## Tests

```bash
./mvnw test
```
