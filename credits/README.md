# credits

Credit origination. Currently provides loan simulation with fixed monthly payments.

## Running locally

| Item | Value |
| --- | --- |
| Port | `8090` |
| Requires | `config-server` (8888), `discovery-server` (8761) and at least one `customers` instance |
| Configuration | `config-repo/credits.yml`, `config-repo/credits-dev.yml` (profile `dev`) |

The service fails fast on startup if the Config Server is unreachable or if a required property is missing.

## Configuration

| Property | Description | Default | `dev` |
| --- | --- | --- | --- |
| `credits.simulation.annual-rate` | Nominal annual interest rate (`0.24` = 24%) | `0.24` | `0.40` |

## Dependencies

| Service | Call | Resolved through |
| --- | --- | --- |
| `customers` | `GET /customers/{id}` | Eureka, client-side load balancing (`http://customers`) |

## Endpoints

### `POST /credits/simulations`

Simulates a loan with fixed monthly payments: `payment = amount × r / (1 − (1 + r)^−n)`, where `r` is the monthly rate and `n` the term in months. The payment is rounded to cents (`HALF_UP`).

```json
{ "customerId": 1, "amount": 100000, "termMonths": 12 }
```

Returns `200 OK` (a simulation is calculated, not stored):

```json
{
  "customerId": 1,
  "customerName": "Ana López",
  "amount": 100000,
  "termMonths": 12,
  "annualRate": 0.24,
  "monthlyPayment": 9455.96
}
```

## Errors

Error responses follow RFC 9457 (`ProblemDetail`). See ADR-002 for the cross-service rules.

| Status | When | Origin | `detail` example |
| --- | --- | --- | --- |
| `400 Bad Request` | Missing or invalid fields (`customerId` missing, `amount` not positive, `termMonths` < 1) | Request validation | Validation message |
| `422 Unprocessable Content` | The referenced customer does not exist | `customers` responds `404` | `Customer not found with ID: 99` |
| `503 Service Unavailable` | `customers` cannot serve the request | Connection refused or timeout, `customers` responds `5xx`, or no `customers` instance is registered | `Customers service unavailable` |
| `500 Internal Server Error` | Any other failure, including other `4xx` from `customers` (an integration bug on our side) | — | — |

`503` errors are logged with their original cause; `422` errors are not logged because they are caller errors.

## Tests

```bash
./mvnw test
```

Tests do not need the Config Server, Eureka or `customers`: the customers client is mocked and the controller is tested with a standalone MockMvc.
