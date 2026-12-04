# NovaPay Payments API

Simulated payments service of **NovaPay Digital Bank**, built as the application under test for the
*Zero-Downtime CI/CD Pipeline with Compliance Gates* DevOps project.

> Educational simulation only. There are no real banking integrations and no real money movement.

**Stack:** Java 21 · Spring Boot 3.5 · Maven · PostgreSQL 16 · Spring Data JPA · Flyway · Actuator ·
springdoc OpenAPI · JUnit 5 · Mockito · Testcontainers · Docker

---

## Quick start

Prerequisites: JDK 21, Maven 3.9+, Docker (for Compose and for the integration tests).

```bash
# 1. Build + run all tests (unit tests, then integration tests, then JaCoCo report)
mvn clean verify

# 2. Run unit tests only (no Docker needed)
mvn test

# 3. Start the whole stack (PostgreSQL + API) with Docker Compose
cp .env.example .env          # then edit POSTGRES_PASSWORD
docker compose up -d --build --wait

# 4. Try it
curl http://localhost:8080/actuator/health
open  http://localhost:8080/swagger-ui.html

# 5. Stop (add -v to also delete the database volume)
docker compose down
```

Run the API directly from Maven against your own PostgreSQL:

```bash
export DB_URL=jdbc:postgresql://localhost:5432/novapay
export DB_USERNAME=<your-user>
export DB_PASSWORD=<your-password>
mvn spring-boot:run
```

---

## Endpoints

| Method | Path | Purpose | Success |
|--------|------|---------|---------|
| POST   | `/api/v1/payments` | Create a payment (status `PENDING`) | 201 + `Location` header |
| GET    | `/api/v1/payments/{paymentId}` | Payment details | 200 |
| GET    | `/api/v1/payments/{paymentId}/status` | Current status only | 200 |
| PATCH  | `/api/v1/payments/{paymentId}/status` | Simulated processor callback: `PENDING` → `COMPLETED`/`FAILED` | 200 |
| GET    | `/api/v1/payments?status=&page=0&size=20` | Paginated history, newest first (size max 100) | 200 |
| GET    | `/actuator/health` | Overall health incl. database | 200 / 503 |
| GET    | `/actuator/health/liveness` | Kubernetes liveness probe (no DB dependency) | 200 / 503 |
| GET    | `/actuator/health/readiness` | Kubernetes readiness probe (includes DB) | 200 / 503 |
| GET    | `/actuator/info` | App name, version, environment, `git-sha` | 200 |
| GET    | `/swagger-ui.html`, `/v3/api-docs` | OpenAPI documentation | 200 |

Error codes: `400` validation / business rule, `404` unknown payment, `409` illegal status change or
concurrent modification, `405`/`415` wrong method / media type, `500` unexpected (no internals leaked).

```bash
# Create
curl -X POST http://localhost:8080/api/v1/payments -H 'Content-Type: application/json' \
  -d '{"senderAccount":"ACC1000001","receiverAccount":"ACC2000002","amount":250.75,"currency":"USD"}'

# Status / details  (use the paymentId returned above)
curl http://localhost:8080/api/v1/payments/<paymentId>/status

# Complete it, or fail it
curl -X PATCH http://localhost:8080/api/v1/payments/<paymentId>/status -H 'Content-Type: application/json' \
  -d '{"status":"COMPLETED"}'
curl -X PATCH http://localhost:8080/api/v1/payments/<paymentId>/status -H 'Content-Type: application/json' \
  -d '{"status":"FAILED","failureReason":"Insufficient funds (simulated)"}'

# History
curl 'http://localhost:8080/api/v1/payments?status=PENDING&page=0&size=10'
```

Every error uses one format:

```json
{
  "timestamp": "2026-01-15T10:15:30.123Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/v1/payments",
  "violations": [ { "field": "amount", "message": "amount must be at least 0.01" } ]
}
```

---

## Configuration (environment variables)

No credentials are in the repository. `DB_USERNAME` and `DB_PASSWORD` have **no defaults**: the app refuses to start without them.

| Variable | Default | Meaning |
|----------|---------|---------|
| `DB_URL` | `jdbc:postgresql://localhost:5432/novapay` | JDBC URL |
| `DB_USERNAME` / `DB_PASSWORD` | *(required)* | Database credentials |
| `DB_POOL_MAX_SIZE` / `DB_POOL_MIN_IDLE` / `DB_CONNECTION_TIMEOUT_MS` | `10` / `2` / `10000` | Connection pool |
| `SERVER_PORT` | `8080` | HTTP port |
| `SHUTDOWN_TIMEOUT` | `30s` | Graceful shutdown wait for in-flight requests |
| `APP_ENVIRONMENT` | `local` | Shown at `/actuator/info` (e.g. `staging`, `prod`, `blue`, `green`) |
| `GIT_SHA` | `unknown` | Shown at `/actuator/info`; set by Docker build arg so the pipeline can verify which build is live |
| `SWAGGER_ENABLED` | `true` | Set `false` to disable Swagger UI / API docs (e.g. in prod) |
| `HEALTH_SHOW_COMPONENTS` | `always` | `never` / `when-authorized` / `always` |
| `LOG_LEVEL_ROOT` / `LOG_LEVEL_APP` | `INFO` | Log levels |
| `JAVA_OPTS` | `-XX:MaxRAMPercentage=75.0 -XX:+ExitOnOutOfMemoryError` | JVM flags in the container |
| `SPRING_PROFILES_ACTIVE` | *(none)* | Standard Spring profile switch |

### Zero-downtime-relevant design choices

* **Graceful shutdown** (`server.shutdown=graceful`): on SIGTERM the app stops accepting new requests and finishes in-flight ones.
  The JVM is PID 1 in the container (`exec java`), so it receives the signal. Compose `stop_grace_period` (40s) > `SHUTDOWN_TIMEOUT` (30s).
* **Liveness vs readiness:** liveness excludes the database (a DB blip must not restart pods); readiness includes it (don't route traffic to an instance that cannot reach the DB).
* **Flyway owns the schema**, Hibernate only validates it (`ddl-auto=validate`). For zero-downtime releases, write migrations
  backward-compatible with the previous app version (expand → migrate → contract).
* **Optimistic locking** (`version` column) prevents lost updates when two instances change the same payment.
* **`/actuator/info` exposes `git-sha`**, so a pipeline can assert the new version is serving traffic before shifting load.

Example Kubernetes probe snippet:

```yaml
livenessProbe:
  httpGet: { path: /actuator/health/liveness, port: 8080 }
  periodSeconds: 10
readinessProbe:
  httpGet: { path: /actuator/health/readiness, port: 8080 }
  periodSeconds: 5
startupProbe:
  httpGet: { path: /actuator/health/liveness, port: 8080 }
  failureThreshold: 30
  periodSeconds: 2
terminationGracePeriodSeconds: 40
```

---

## Project layout and purpose of each file

```
novapay/
├── pom.xml                         Dependencies and build (Surefire + Failsafe + JaCoCo); produces target/novapay.jar
├── Dockerfile                      Multi-stage build; slim JRE, non-root user, HEALTHCHECK, graceful-shutdown entrypoint
├── .dockerignore                   Keeps target/, .git, .env and docs out of the build context
├── docker-compose.yml              PostgreSQL 16 + API with health-gated startup; credentials come from .env
├── .env.example                    Template for local Compose settings (copy to .env, which is git-ignored)
├── .github/workflows/ci.yml        GitHub Actions: `mvn clean verify`, upload reports/jar, Docker Compose smoke test
├── src/main/java/com/novapay/
│   ├── NovaPayApplication.java     Spring Boot entry point
│   ├── controller/PaymentController.java   REST endpoints; validation and HTTP codes only
│   ├── service/PaymentService.java         Business rules: status lifecycle, currency/amount checks, paging
│   ├── repository/PaymentRepository.java   Spring Data JPA repository
│   ├── entity/Payment.java, PaymentStatus.java   JPA entity (UUID id, optimistic lock) and status lifecycle
│   ├── dto/                        Request/response records, PageResponse, ApiErrorResponse
│   ├── exception/                  Domain exceptions + GlobalExceptionHandler (one error format everywhere)
│   └── config/OpenApiConfig.java   OpenAPI metadata (title, version from build info)
├── src/main/resources/
│   ├── application.yml             All configuration, driven by environment variables
│   └── db/migration/               V1 payments table + constraints, V2 indexes (Flyway)
└── src/test/java/com/novapay/
    ├── entity/PaymentStatusTest.java            Lifecycle transition matrix
    ├── service/PaymentServiceTest.java          Service logic with Mockito
    ├── controller/PaymentControllerTest.java    HTTP layer, validation and error format (@WebMvcTest)
    └── integration/PaymentApiIT.java            Full stack on real PostgreSQL via Testcontainers; runs in `mvn verify`
```

### How the tests are split

* `*Test` classes run in `mvn test` (Surefire) and need no Docker.
* `*IT` classes run in the `integration-test` phase (Failsafe) using Testcontainers with `postgres:16-alpine`.
  If Docker is not available they are **skipped, not failed** (`@Testcontainers(disabledWithoutDocker = true)`);
  in GitHub Actions (`ubuntu-latest`) Docker is present, so they run.
* JaCoCo writes the coverage report to `target/site/jacoco/index.html` (no threshold is enforced yet; that is a natural compliance gate for your pipeline).

---

## Verification status (what was and was not actually executed)

This project was generated in a sandbox that has **no network route to Maven Central and no Docker**.
Accordingly:

**Executed and passed**
* `pom.xml` is well-formed XML; `application.yml`, `docker-compose.yml` and `ci.yml` parse as valid YAML
  (this caught and fixed a real YAML bug in the Compose file).
* A `javac` pass over all Java sources reported **no syntax errors** (only "package does not exist" errors, which is expected without the Spring jars).
  This is a syntax check only, **not** a full compilation.
* Flyway migrations `V1` and `V2` were applied to a real **PostgreSQL 16** instance: both run cleanly, resulting column types are the ones Hibernate's
  `ddl-auto=validate` expects, the `CHECK` constraints reject zero amounts, identical sender/receiver and unknown statuses, and the history query uses the new index.

**NOT executed (please run these first)**
* `mvn clean verify` (dependency resolution, full compilation, all unit and integration tests, JaCoCo).
* `docker build`, `docker compose up`, the container `HEALTHCHECK`, and the GitHub Actions workflow.
* Actual application start-up (Spring context, Hibernate schema validation against the migrated DB).

The tests are written to pass, but they have not been run. If anything fails on first run, the most likely
causes are a dependency-version mismatch or a small Spring API detail; the error messages will point to the exact line.
