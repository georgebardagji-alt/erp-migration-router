# ERP Migration Router

Demo integration platform showing how to migrate warehouses from **SAP ECC** to **SAP S/4HANA** one at a time
(strangler fig pattern): an nginx gateway routes each warehouse to the old or new ERP, mirrors traffic to S/4HANA
in shadow mode, and a reconciliation service measures whether both systems return the same business data before
each cutover.

## Modules

| Module | Type | Role |
|---|---|---|
| `canonical-model` | Library | Canonical order model shared by the adapter and reconciliation |
| `mock-ecc` | Spring Boot app | Fake SAP ECC |
| `mock-s4` | Spring Boot app | Fake SAP S/4HANA (OData v2), with seeded discrepancies |
| `order-adapter` | Spring Boot app | Calls one ERP, maps to canonical, records calls — runs as `adapter-ecc` and `adapter-s4` |
| `auth-validator` | Spring Boot app | Validates Keycloak JWTs for nginx `auth_request` |
| `reconciliation-service` | Spring Boot app | Compares ECC and S/4 answers, exposes warehouse readiness |

## Build

Requires JDK 25, Maven 3.9+ (or the Maven Wrapper) and a running Docker: the `order-adapter` and
`reconciliation-service` tests start a real MySQL with Testcontainers.

```bash
./mvnw clean package          # builds all modules
./mvnw -pl order-adapter -am package   # one module and the modules it depends on
```

## Run

```bash
cp .env.example .env          # then set your own passwords
mkcert -install
mkdir -p gateway/certs
mkcert -cert-file gateway/certs/localhost.pem -key-file gateway/certs/localhost-key.pem localhost 127.0.0.1

docker compose up --build -d
./scripts/check-auth.sh                    # which tokens the gateway accepts and refuses
./scripts/check-routing.sh                 # one order per migration phase
./scripts/check-reconciliation.sh          # 40 shadowed orders and the verdict (1 minute)
./scripts/cutover.sh BE01 CUTOVER          # move a warehouse to S/4; SHADOW rolls it back
```

Orders are served on `https://localhost:8443/api/v1/warehouses/{warehouse}/orders/{orderId}`. The phase of each
warehouse is one line in `gateway/conf/migration-waves.conf`.

Every call needs an access token from Keycloak (OAuth 2.0 client credentials):

```bash
TOKEN=$(./scripts/get-token.sh wms-client)
curl -k https://localhost:8443/api/v1/warehouses/BE01/orders/4500123 -H "Authorization: Bearer $TOKEN"
```

| Client | Scope | Can read |
|---|---|---|
| `wms-client` | `orders.read` | Orders |
| `ops-client` | `reconciliation.read` | Reconciliation results |

## Is a warehouse ready for S/4?

```bash
TOKEN=$(./scripts/get-token.sh ops-client)
curl -k "https://localhost:8443/api/v1/reconciliation/readiness?warehouse=BE01" -H "Authorization: Bearer $TOKEN"
curl -k "https://localhost:8443/api/v1/reconciliation/results?warehouse=BE01&status=MISMATCH" -H "Authorization: Bearer $TOKEN"
```

`READY` needs at least 500 **different** orders compared and a match rate of 99.5 % over the last 7 days. After a fix,
add `&since=2027-01-01T20:00:00Z` to measure from the time of the fix. For a demo, start the stack with
`RECONCILIATION_MIN_ORDERS=40`.

## Design documents

- [Architecture](docs/01-architecture.md)
- [Database schema](docs/02-database-schema.md)
- [UML class design](docs/03-uml-class-design.md)

## Known simplifications

- `recon_app` has `SELECT` on `integration.*` instead of only `integration.erp_call`:
  the init script runs before Flyway creates the table, and MySQL refuses a grant
  on a table that does not exist. Access is still read-only.
