# NovaPay Payments API

Simulated payments service of **NovaPay Digital Bank**, built as the application under test for the
*Zero-Downtime CI/CD Pipeline with Compliance Gates* DevOps project.

> Educational simulation only. There are no real banking integrations and no real money movement.

**Stack:** Java 21 · Spring Boot 4.0.10 · Maven · PostgreSQL 16 · Redis 7 · Spring Session · Spring Data JPA · Flyway · Actuator ·
springdoc OpenAPI · JUnit 5 · Mockito · Testcontainers · Docker

---

## Quick start

Prerequisites: JDK 21, Maven 3.9+, Docker (for Compose and for the integration tests).

```bash
# 1. Build + run all tests (unit tests, then integration tests, then JaCoCo report)
mvn clean verify

# 2. Run unit tests only (no Docker needed)
mvn test

# 3. Start the whole stack (PostgreSQL + Redis + API) with Docker Compose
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
| POST   | `/api/v1/demo-session` | Create a synthetic Redis-backed HTTP session | 200 |
| GET    | `/api/v1/demo-session` | Retrieve the existing demo session | 200 / 404 |
| DELETE | `/api/v1/demo-session` | Invalidate the demo session | 204 |
| GET    | `/actuator/health` | Overall health incl. database and Redis | 200 / 503 |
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
| `REDIS_HOST` / `REDIS_PORT` | `localhost` / `6379` | Redis connection settings |
| `REDIS_TIMEOUT` | `2s` | Redis command timeout |
| `REDIS_SESSION_NAMESPACE` | `novapay:sessions` | Spring Session Redis key namespace |
| `SESSION_TIMEOUT` | `30m` | HTTP session lifetime |
| `SESSION_COOKIE_SECURE` | `false` | Set `true` when served over HTTPS |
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
├── docker-compose.yml              PostgreSQL 16 + Redis 7 + API with health-gated startup; credentials come from .env
├── .env.example                    Template for local Compose settings (copy to .env, which is git-ignored)
├── .github/workflows/ci.yml        GitHub Actions: `mvn clean verify`, upload reports/jar, Docker Compose smoke test
├── src/main/java/com/novapay/
│   ├── NovaPayApplication.java     Spring Boot entry point
│   ├── controller/PaymentController.java   Payment REST endpoints; validation and HTTP codes only
│   ├── controller/DemoSessionController.java Synthetic Redis-backed session demonstration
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
* `*IT` classes run in the `integration-test` phase (Failsafe) using PostgreSQL 16 and Redis 7 Testcontainers.
  If Docker is not available they are **skipped, not failed** (`@Testcontainers(disabledWithoutDocker = true)`);
  in GitHub Actions (`ubuntu-latest`) Docker is present, so they run.
* JaCoCo writes the coverage report to `target/site/jacoco/index.html`; the configured line and branch coverage thresholds are enforced during verification.

---

## Verification status

**Local verification evidence — 8 December 2026**

The following checks were executed successfully:

- `mvn clean verify` completed with `BUILD SUCCESS`.
- Surefire: 52 unit tests passed; zero failures, errors or skips.
- Failsafe: 17 integration tests passed; zero failures, errors or skips.
- Integration tests used PostgreSQL 16 and Redis 7 Testcontainers.
- Redis-backed session lifecycle was tested: create, retrieve using the session cookie, invalidate, and confirm the invalidated session is unavailable.
- Application health integration testing verified both database and Redis health components.
- JaCoCo reported that all configured coverage checks were met.
- Docker Compose configuration passed `docker compose config --quiet`.
- `git diff --check` reported no whitespace errors.

The Redis session endpoint is an educational demonstration. It stores only a synthetic session identifier and creation timestamp; it does not implement customer authentication or store payment information.

**Scope and limitations**

- Docker Compose runs a single Redis 7 service with append-only persistence and a named data volume. This is a local development configuration, not a highly available Redis cluster.
- Redis stores HTTP session state only. PostgreSQL remains the durable source of truth for payment and transaction data.
- The Redis Testcontainer integration test validates application session behaviour against Redis. It does not demonstrate session sharing between the Minikube Blue and Green deployments.
- A Redis deployment, persistence strategy, availability design and cross-colour session-continuity test for Kubernetes remain unimplemented.
- Production HTTPS deployments must set `SESSION_COOKIE_SECURE=true`.
- A successful local build and test run does not establish production readiness or regulatory compliance.

## AI Assistance and Attribution

AI tools assisted with technical research, documentation drafting,
troubleshooting and review. The learner is responsible for the
design decisions, implementation, execution, validation and
understanding of the work presented here. All implementation
claims are subject to the evidence and limitations documented
in this repository.
