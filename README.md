# Legacy to Modulith Strangler Fig

> **Incremental modernization of a legacy catalog-and-subscription API using characterization tests, Strangler Fig routing and Spring Modulith boundaries.**

## Problem Statement

Organizations running legacy monoliths face a critical challenge: how to modernize without disrupting existing customers. A "big bang" rewrite is high-risk—extended downtime, data loss potential, and all-or-nothing deployment. This POC demonstrates a **safe, incremental migration** using the Strangler Fig pattern with Spring Modulith for architectural governance.

**Synthetic Scenario**: A catalog-and-subscription API (products, categories, customer subscriptions) running on an intentionally coupled legacy Spring Boot application. We modernize the catalog module first, routing read traffic through an nginx proxy while preserving the legacy system as fallback.

## Architecture at a Glance

```
┌─────────────────────────────────────────────────────────────────┐
│                      Strangler Proxy (nginx:8080)               │
│  Routes traffic based on X-Migration-Phase header              │
└────────────────────────────┬────────────────────────────────────┘
                             │
        ┌────────────────────┼────────────────────┐
        ▼                    ▼                    ▼
┌───────────────┐    ┌───────────────┐    ┌───────────────┐
│  Legacy App   │    │  Modern App   │    │  Databases    │
│  (port 8081)  │    │  (port 8082)  │    │               │
│               │    │               │    │ legacy_db     │
│ Monolithic    │    │ Spring        │    │ modern_db     │
│ Catalog + Sub │    │ Modulith:     │    │               │
│ Single Writer │    │ • catalog     │    │ Separate      │
│               │    │ • subscriptions│   │ schemas per   │
│ PostgreSQL    │    │ • billing     │    │ module        │
└───────────────┘    └───────────────┘    └───────────────┘
```

### Migration Phases

| Phase | Catalog Reads | Catalog Writes | Sub Reads | Sub Writes | Billing |
|-------|--------------|----------------|-----------|------------|---------|
| 0 (Baseline) | Legacy | Legacy | Legacy | Legacy | N/A |
| 1 | **Modern** | Legacy | Legacy | Legacy | N/A |
| 2 | **Modern** | Legacy | **Modern** | Legacy | Modern |
| 3 (Future) | **Modern** | **Modern** | **Modern** | **Modern** | Modern |

### Key Capabilities Demonstrated

- ✅ **Characterization Tests**: Capture exact legacy behavior before migration
- ✅ **Strangler Fig Proxy**: Deterministic, reversible routing via nginx
- ✅ **Spring Modulith**: Enforced module boundaries with build-time verification
- ✅ **Data Migration**: Idempotent backfill with logical checksum verification
- ✅ **Rollback**: Instant traffic switch via header, zero data loss
- ✅ **API Parity**: Automated comparison of legacy vs modern responses

## Trade-offs and ADRs

| ADR | Decision | Rationale |
|-----|----------|-----------|
| [001](docs/adr/001-strangler-vs-big-bang.md) | Strangler Fig over Big Bang | Zero-downtime, reversible, incremental validation |
| [002](docs/adr/002-modulith-vs-microservices.md) | Spring Modulith over Microservices | Operational simplicity, single deployable, enforced boundaries |
| [003](docs/adr/003-data-ownership.md) | Single Writer per Phase | No dual-write complexity, instant rollback, clear ownership |

## Quick Start

### Prerequisites

- Java 21
- Maven 3.9+
- Docker & Docker Compose v2
- 4GB+ RAM for containers

### Start the Demo

```bash
# Clone and enter
git clone <this-repo>
cd legacy-to-modulith-strangler

# Start all services
docker-compose up -d

# Wait for health checks (30-60s)
docker-compose ps

# Run automated demo
chmod +x scripts/demo.sh
./scripts/demo.sh
```

### Manual Phase Testing

```bash
# Phase 0: All legacy
curl -H "X-Migration-Phase: 0" http://localhost:8080/api/products

# Phase 1: Catalog reads → modern
curl -H "X-Migration-Phase: 1" http://localhost:8080/api/products

# Phase 2: Subscription reads → modern
curl -H "X-Migration-Phase: 2" http://localhost:8080/api/subscriptions?email=john.doe@example.com

# Rollback test
curl -H "X-Migration-Phase: 1" -H "X-Force-Legacy: true" http://localhost:8080/api/products

# Migration status
curl http://localhost:8080/migration/status
```

### Run Tests

```bash
# Legacy app characterization tests
cd legacy-app && ../mvnw verify

# Modern app tests (includes module verification)
cd modern-app && ../mvnw verify
```

## Failure Lab

### Scenario: Modern Backend Unavailable During Phase 1

```bash
# Simulate modern app failure
docker-compose stop modern-app

# Traffic automatically routes to legacy (proxy health check fails)
curl -H "X-Migration-Phase: 1" http://localhost:8080/api/products
# Returns legacy data - zero downtime!

# Restore modern
docker-compose start modern-app
```

### Scenario: Data Mismatch Detection

```bash
# Run parity verification
cd modern-app && ../mvnw test -Dtest=MigrationParityTest

# If mismatch found:
# 1. Proxy instantly rolls back via X-Force-Legacy header
# 2. Legacy database untouched (single writer)
# 3. Fix modern, re-verify, re-attempt cutover
```

### Scenario: Illegal Module Dependency

```bash
# Add illegal import in catalog service:
# @Autowired SubscriptionService subscriptionService;

# Run verification
cd modern-app && ../mvnw test -Dtest=ModuleStructureTest
# FAILS: "Module 'catalog' must not depend on module 'subscriptions'"
```

## Testing and Quality

| Layer | Tool | Coverage |
|-------|------|----------|
| Unit | JUnit 5, Mockito | Service logic |
| Integration | Testcontainers (PostgreSQL) | Repository, Controller |
| Architecture | Spring Modulith `ApplicationModules.verify()` | Module boundaries |
| Migration Parity | Custom tests | Legacy vs Modern API equivalence |
| Static Analysis | SpotBugs, Checkstyle | Code quality |
| Security | OWASP Dependency Check | Vulnerabilities |

### CI Pipeline

```yaml
# .github/workflows/ci.yml
- Build & Test (Legacy + Modern)
- Static Analysis (SpotBugs, Checkstyle)
- Module Verification (Spring Modulith)
- Migration Parity Tests
- Docker Build Verification
- Dependency Check (OWASP)
```

## API and Contracts

### OpenAPI Specs

- Legacy: `http://localhost:8081/swagger-ui.html`
- Modern: `http://localhost:8082/swagger-ui.html`
- Proxy: Routes to appropriate backend

### Key Endpoints

```bash
# Products (migrated in Phase 1)
GET    /api/products?category=BOOKS
GET    /api/products/{id}
POST   /api/products
PUT    /api/products/{id}
DELETE /api/products/{id}

# Subscriptions (migrated in Phase 2 for reads)
GET    /api/subscriptions?email=...
GET    /api/subscriptions/{id}
POST   /api/subscriptions
POST   /api/subscriptions/{id}/cancel
POST   /api/subscriptions/{id}/pause
POST   /api/subscriptions/{id}/resume

# Billing (Modern only)
GET    /api/billing?email=...
GET    /api/billing/pending
POST   /api/billing/{id}/process

# Migration Status
GET    /migration/status
```

### Example Requests

```bash
# Create product
curl -X POST -H "Content-Type: application/json" \
  -d '{"name":"New Book","price":39.99,"category":"BOOKS","sku":"BOOK-NEW-001","stockQuantity":50}' \
  http://localhost:8080/api/products

# Create subscription
curl -X POST -H "Content-Type: application/json" \
  -d '{"customerEmail":"user@example.com","customerName":"User","productId":"a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11","billingCycleDay":1}' \
  http://localhost:8080/api/subscriptions
```

## Known Limitations and Next Steps

### Current Limitations

1. **Subscription Writes**: Still in legacy (Phase 2 only migrates reads)
2. **No CDC**: Data sync is one-time backfill; real-time sync would need Debezium
3. **Single-Region**: No multi-region deployment demonstrated
4. **No Auth**: API unsecured for demo simplicity
5. **Billing Simulator**: No real payment integration

### Future Enhancements

- [ ] Phase 3: Full migration of subscription writes
- [ ] CDC with Debezium for real-time data sync
- [ ] OpenRewrite recipes for automated legacy code transformation
- [ ] Canary deployment with weighted routing
- [ ] Observability: Distributed tracing (Jaeger), custom metrics
- [ ] Security: OAuth2/OIDC, API gateway integration
- [ ] Performance: Load testing, connection pooling tuning

## Project Structure

```
legacy-to-modulith-strangler/
├── legacy-app/              # Legacy monolith (Spring Boot)
│   ├── src/main/java/...    # Coupled CatalogService
│   ├── src/test/...         # Characterization tests
│   └── Dockerfile
├── modern-app/              # Modern modulith (Spring Boot + Modulith)
│   ├── src/main/java/...
│   │   ├── catalog/         # Module: products
│   │   ├── subscriptions/   # Module: subscriptions
│   │   ├── billing/         # Module: billing simulation
│   │   └── shared/          # Shared types
│   ├── src/test/...         # Module + parity tests
│   └── Dockerfile
├── strangler-proxy/         # nginx configuration
├── scripts/                 # demo.sh, cleanup.sh
├── docs/
│   ├── architecture.md      # C4 + sequence diagrams
│   ├── adr/                 # Architecture Decision Records
│   ├── versions.md          # Dependency versions
│   └── validation.md        # This guide
├── compose.yaml             # Docker Compose
├── pom.xml                  # Parent Maven POM
└── README.md
```

## License

MIT License - see [LICENSE](LICENSE)

---

*Built as part of the Architecture Portfolio Volume 2 POC series.*