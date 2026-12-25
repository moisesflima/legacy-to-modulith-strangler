# Validation Guide

## Prerequisites

- Java 21
- Maven 3.9+
- Docker & Docker Compose
- curl, jq (for demo script)

## Local Development

### Start All Services

```bash
docker-compose up -d
```

### Verify Services

```bash
# Check all containers healthy
docker-compose ps

# Legacy app
curl http://localhost:8081/actuator/health

# Modern app
curl http://localhost:8082/actuator/health

# Proxy
curl http://localhost:8080/migration/status
```

### Run Tests

```bash
# Legacy app tests
cd legacy-app && ../mvnw verify

# Modern app tests (includes module verification)
cd modern-app && ../mvnw verify
```

## Migration Phase Validation

### Phase 0: Baseline (All Legacy)

```bash
# Products via legacy
curl -H "X-Migration-Phase: 0" http://localhost:8080/api/products | jq '.content[].name'

# Subscriptions via legacy
curl -H "X-Migration-Phase: 0" http://localhost:8080/api/subscriptions?email=john.doe@example.com | jq '.content[].id'
```

### Phase 1: Catalog Reads to Modern

```bash
# Products via modern
curl -H "X-Migration-Phase: 1" http://localhost:8080/api/products | jq '.content[].name'

# Subscriptions still via legacy
curl -H "X-Migration-Phase: 1" http://localhost:8080/api/subscriptions?email=john.doe@example.com | jq '.content[].id'

# Verify X-Backend-Used header
curl -v -H "X-Migration-Phase: 1" http://localhost:8080/api/products 2>&1 | grep X-Backend-Used
```

### Phase 2: Subscription Reads to Modern

```bash
# Subscriptions via modern (reads only)
curl -H "X-Migration-Phase: 2" http://localhost:8080/api/subscriptions?email=john.doe@example.com | jq '.content[].id'

# Writes still go to legacy
curl -X POST -H "X-Migration-Phase: 2" -H "Content-Type: application/json" \
  http://localhost:8080/api/subscriptions \
  -d '{"customerEmail":"test@example.com","customerName":"Test","productId":"c2eebc99-9c0b-4ef8-bb6d-6bb9bd380a13","billingCycleDay":1}' \
  -v 2>&1 | grep X-Backend-Used
```

### Rollback Test

```bash
# Force legacy even in phase 1
curl -H "X-Migration-Phase: 1" -H "X-Force-Legacy: true" http://localhost:8080/api/products -v 2>&1 | grep X-Backend-Used
# Should show: X-Backend-Used: legacy_backend
```

## Data Parity Verification

### Product Count Parity

```bash
LEGACY_COUNT=$(curl -s -H "X-Migration-Phase: 0" http://localhost:8080/api/products | jq '.totalElements')
MODERN_COUNT=$(curl -s -H "X-Migration-Phase: 1" http://localhost:8080/api/products | jq '.totalElements')
echo "Legacy: $LEGACY_COUNT, Modern: $MODERN_COUNT"
```

### Product Detail Parity

```bash
ID="a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11"
LEGACY=$(curl -s -H "X-Migration-Phase: 0" http://localhost:8080/api/products/$ID | jq -S .)
MODERN=$(curl -s -H "X-Migration-Phase: 1" http://localhost:8080/api/products/$ID | jq -S .)
diff <(echo "$LEGACY") <(echo "$MODERN") && echo "IDENTICAL" || echo "DIFFERENT"
```

### Subscription Parity

```bash
EMAIL="john.doe@example.com"
LEGACY=$(curl -s -H "X-Migration-Phase: 0" "http://localhost:8080/api/subscriptions?email=$EMAIL" | jq -S .)
MODERN=$(curl -s -H "X-Migration-Phase: 2" "http://localhost:8080/api/subscriptions?email=$EMAIL" | jq -S .)
diff <(echo "$LEGACY") <(echo "$MODERN") && echo "IDENTICAL" || echo "DIFFERENT"
```

## Module Verification (Modern App)

```bash
cd modern-app
../mvnw test -Dtest=ModuleStructureTest
```

Expected output: Tests pass, verifying:
- Module structure (catalog, subscriptions, billing)
- Dependency rules (catalog → none, subscriptions → catalog, billing → subscriptions)
- No illegal dependencies

## Architecture Verification

```bash
# Generate module diagrams
cd modern-app
../mvnw spring-modulith:document
# Check target/modulith-docs/ for PlantUML files
```

## Demo Script

```bash
chmod +x scripts/demo.sh
./scripts/demo.sh
```

## Cleanup

```bash
chmod +x scripts/cleanup.sh
./scripts/cleanup.sh
```

## Expected Test Results

### Legacy App
- 19 characterization tests (database + API)
- All capturing baseline behavior for migration comparison

### Modern App
- Module structure verification tests
- Catalog service/controller tests (10+ tests)
- Subscription service/controller tests (9+ tests)
- Migration parity tests (10 tests comparing legacy vs modern behavior)
- Total: ~40+ tests

### CI Pipeline
- Build, test, static analysis (SpotBugs, Checkstyle)
- Docker build verification
- Dependency check (OWASP)
- Documentation generation

## Troubleshooting

### Port Conflicts
```bash
# Check what's using ports
lsof -i :8080 -i :8081 -i :8082 -i :5432 -i :5433
```

### Database Connection Issues
```bash
# Check PostgreSQL logs
docker-compose logs postgres-legacy
docker-compose logs postgres-modern

# Connect directly
docker exec -it legacy-postgres psql -U legacy_user -d legacy_db
docker exec -it modern-postgres psql -U modern_user -d modern_db
```

### Module Verification Failures
If `ApplicationModules.verify()` fails:
1. Check test output for specific dependency violation
2. Ensure no internal package imports across modules
3. Verify `module-info.java` exports only `api` and `events` packages

### Proxy Routing Issues
```bash
# Check nginx config
docker exec strangler-proxy nginx -t

# View nginx logs
docker-compose logs strangler-proxy
```