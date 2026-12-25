# Migration Playbook

> Step-by-step guide for executing the Strangler Fig migration from legacy to Spring Modulith.

## Overview

This playbook documents the exact steps to migrate the catalog-and-subscription API from the legacy monolith to the modern Spring Modulith application, using the nginx Strangler Proxy for traffic routing.

## Prerequisites

- All services deployed and healthy (see `docs/validation.md`)
- Characterization test baselines captured and stored
- Team understands rollback procedures
- Communication plan for stakeholders

## Phase 0: Baseline Establishment (Pre-Migration)

### Objective
Capture exact legacy behavior before any migration activity.

### Steps

1. **Start Legacy Only**
   ```bash
   docker-compose up -d postgres-legacy legacy-app strangler-proxy
   ```

2. **Run Full Characterization Suite**
   ```bash
   cd legacy-app && ../mvnw verify
   ```
   - Captures: Product listing, filtering, detail, CRUD
   - Captures: Subscription listing, detail, CRUD, state transitions
   - Captures: Cross-domain queries (revenue, products with subscriptions)
   - Captures: Error responses (404, 409, 400)

3. **Export Baseline Artifacts**
   ```bash
   # Save API responses for comparison
   curl -H "X-Migration-Phase: 0" http://localhost:8080/api/products > baseline/products-list.json
   curl -H "X-Migration-Phase: 0" http://localhost:8080/api/products/a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11 > baseline/product-detail.json
   curl -H "X-Migration-Phase: 0" "http://localhost:8080/api/subscriptions?email=john.doe@example.com" > baseline/subscriptions-list.json
   ```

4. **Verify Data Checksums**
   ```bash
   # Legacy database
   docker exec legacy-postgres psql -U legacy_user -d legacy_db -c "
   SELECT md5(string_agg(id::text || name || price::text || category || sku, '' ORDER BY id))
   FROM products WHERE is_active = true;
   "
   ```

5. **Sign-off**
   - [ ] Characterization tests pass (19 tests)
   - [ ] Baseline artifacts stored
   - [ ] Data checksums recorded
   - [ ] Team acknowledges baseline

---

## Phase 1: Catalog Read Migration

### Objective
Route `GET /api/products*` traffic to modern app while keeping all writes in legacy.

### Pre-conditions
- [ ] Phase 0 sign-off complete
- [ ] Modern app deployed with seed data
- [ ] Modern app characterization tests pass
- [ ] Migration parity tests pass (legacy vs modern API equivalence)

### Steps

1. **Start Modern App**
   ```bash
   docker-compose up -d postgres-modern modern-app
   # Wait for health checks
   ```

2. **Verify Modern App Readiness**
   ```bash
   # Direct modern app access
   curl http://localhost:8082/api/products
   curl http://localhost:8082/api/products/a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11
   
   # Run parity tests
   cd modern-app && ../mvnw test -Dtest=MigrationParityTest
   ```

3. **Data Backfill Verification**
   ```bash
   # Compare checksums
   LEGACY_CHECKSUM=$(docker exec legacy-postgres psql -U legacy_user -d legacy_db -t -c "
   SELECT md5(string_agg(id::text || name || price::text || category || sku, '' ORDER BY id))
   FROM products WHERE is_active = true;
   ")
   
   MODERN_CHECKSUM=$(docker exec modern-postgres psql -U modern_user -d modern_db -t -c "
   SELECT md5(string_agg(id::text || name || price::text || category || sku, '' ORDER BY id))
   FROM catalog_products WHERE is_active = true;
   ")
   
   echo "Legacy: $LEGACY_CHECKSUM"
   echo "Modern: $MODERN_CHECKSUM"
   # Must match exactly
   ```

4. **Enable Phase 1 Routing**
   ```bash
   # Test with phase header
   curl -H "X-Migration-Phase: 1" http://localhost:8080/api/products
   curl -H "X-Migration-Phase: 1" http://localhost:8080/api/products?category=BOOKS
   
   # Verify X-Backend-Used header shows modern_backend
   curl -v -H "X-Migration-Phase: 1" http://localhost:8080/api/products 2>&1 | grep X-Backend-Used
   ```

5. **Smoke Tests**
   ```bash
   # Product listing
   curl -H "X-Migration-Phase: 1" http://localhost:8080/api/products | jq '.totalElements'
   # Should be 5 (same as legacy)
   
   # Product detail
   curl -H "X-Migration-Phase: 1" http://localhost:8080/api/products/a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11 | jq '.price'
   # Should be 49.99
   
   # Subscriptions still legacy
   curl -H "X-Migration-Phase: 1" "http://localhost:8080/api/subscriptions?email=john.doe@example.com" | jq '.content[0].id'
   # Should be 11111111-1111-1111-1111-111111111111
   ```

6. **Monitoring Period (30 min minimum)**
   - Watch error rates in proxy logs
   - Compare response times legacy vs modern
   - Verify no 5xx errors

7. **Rollback Test**
   ```bash
   # Force legacy via header
   curl -H "X-Migration-Phase: 1" -H "X-Force-Legacy: true" http://localhost:8080/api/products -v 2>&1 | grep X-Backend-Used
   # Must show legacy_backend
   
   # Verify legacy data returned
   curl -H "X-Migration-Phase: 1" -H "X-Force-Legacy: true" http://localhost:8080/api/products/a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11
   ```

8. **Sign-off**
   - [ ] Parity tests pass (10/10)
   - [ ] Smoke tests pass
   - [ ] Rollback verified
   - [ ] No errors in monitoring period
   - [ ] Team acknowledges Phase 1 complete

---

## Phase 2: Subscription Read Migration (Optional)

### Objective
Route `GET /api/subscriptions*` traffic to modern app. Writes remain in legacy.

### Pre-conditions
- [ ] Phase 1 sign-off complete
- [ ] Modern subscription module verified
- [ ] Billing module deployed (new capability)

### Steps

1. **Verify Modern Subscriptions**
   ```bash
   curl http://localhost:8082/api/subscriptions?email=john.doe@example.com
   curl http://localhost:8082/api/subscriptions/11111111-1111-1111-1111-111111111111
   ```

2. **Enable Phase 2 Routing**
   ```bash
   curl -H "X-Migration-Phase: 2" "http://localhost:8080/api/subscriptions?email=john.doe@example.com"
   curl -H "X-Migration-Phase: 2" http://localhost:8080/api/subscriptions/11111111-1111-1111-1111-111111111111
   
   # Verify writes still go to legacy
   curl -X POST -H "X-Migration-Phase: 2" -H "Content-Type: application/json" \
     http://localhost:8080/api/subscriptions \
     -d '{"customerEmail":"test@example.com","customerName":"Test","productId":"c2eebc99-9c0b-4ef8-bb6d-6bb9bd380a13","billingCycleDay":1}' \
     -v 2>&1 | grep X-Backend-Used
   # Must show legacy_backend
   ```

3. **Test Billing Module (Modern Only)**
   ```bash
   curl http://localhost:8080/api/billing/pending
   curl -X POST http://localhost:8080/api/billing/{id}/process
   ```

4. **Sign-off**
   - [ ] Subscription read parity verified
   - [ ] Write routing to legacy confirmed
   - [ ] Billing module functional
   - [ ] Team acknowledges Phase 2 complete

---

## Phase 3: Full Migration (Future)

### Objective
Migrate all writes to modern app. Decommission legacy.

### Steps (Planned)

1. **Enable Modern Writes**
   - Update proxy to route POST/PUT/DELETE to modern
   - Implement dual-write validation period (if required)
   - Cut over catalog writes first, then subscriptions

2. **Data Reconciliation**
   - Final checksum comparison
   - Row-count verification
   - Referential integrity checks

3. **Legacy Decommission**
   - Stop legacy app container
   - Archive legacy database
   - Remove legacy from proxy config
   - Update DNS/load balancer

4. **Post-Migration Validation**
   - Full test suite against modern only
   - Performance baseline comparison
   - Security scan

---

## Rollback Procedures

### Emergency Rollback (Any Phase)

**Trigger**: Critical error rate > 1%, data corruption detected, or business decision.

**Time to Execute**: < 30 seconds

```bash
# Option 1: Header-based (instant, per-request)
curl -H "X-Migration-Phase: 1" -H "X-Force-Legacy: true" http://localhost:8080/api/products

# Option 2: Proxy config change (all traffic)
# Edit strangler-proxy/nginx.conf: set default phase to 0
docker-compose restart strangler-proxy

# Option 3: Stop modern app (traffic fails over to legacy)
docker-compose stop modern-app
```

**Verification**:
1. Run characterization suite against legacy
2. Confirm zero data loss (legacy DB untouched)
3. Communicate rollback to stakeholders

### Phase-Specific Rollbacks

| Phase | Rollback Action | Data Impact |
|-------|----------------|-------------|
| 1 | Set phase=0 or X-Force-Legacy | None (legacy owns writes) |
| 2 | Set phase=1 | None (legacy owns writes) |
| 3 | Restore legacy writes + proxy phase=0 | Requires data sync verification |

---

## Risk Assessment

| Risk | Likelihood | Impact | Mitigation |
|------|------------|--------|------------|
| Data mismatch after backfill | Low | High | Checksum verification, parity tests |
| Proxy routing bug | Low | High | Comprehensive routing tests, X-Backend-Used header |
| Modern app crash | Medium | Medium | Health checks, auto-failover to legacy |
| Performance regression | Medium | Medium | Load testing pre-migration, monitoring |
| Module boundary violation | Low | High | Spring Modulith verification in CI |
| Schema drift | Low | High | Flyway migrations, separate databases |

---

## Communication Plan

### Pre-Migration
- [ ] Stakeholder notification (1 week before)
- [ ] Runbook distributed to on-call
- [ ] Rollback procedure reviewed with team

### During Migration
- [ ] Phase transition announcements (Slack/Teams)
- [ ] Real-time monitoring dashboard shared
- [ ] Issue escalation path defined

### Post-Migration
- [ ] Migration completion notification
- [ ] Metrics comparison report (latency, errors, throughput)
- [ ] Retrospective scheduled (1 week after)

---

## Success Criteria

### Phase 1 (Catalog Reads)
- [ ] 100% API parity (all 10 parity tests pass)
- [ ] Zero 5xx errors during monitoring period
- [ ] P99 latency < 1.5x legacy baseline
- [ ] Rollback executed and verified in < 30s

### Phase 2 (Subscription Reads)
- [ ] 100% API parity for read endpoints
- [ ] Write routing to legacy confirmed
- [ ] Billing module operational

### Overall
- [ ] Zero data loss incidents
- [ ] Zero customer-facing downtime
- [ ] All characterization tests pass post-migration
- [ ] Module verification passes in CI

---

## Appendix: Quick Reference Commands

```bash
# Service status
docker-compose ps

# Logs
docker-compose logs -f strangler-proxy
docker-compose logs -f legacy-app
docker-compose logs -f modern-app

# Database access
docker exec -it legacy-postgres psql -U legacy_user -d legacy_db
docker exec -it modern-postgres psql -U modern_user -d modern_db

# Test specific phase
curl -H "X-Migration-Phase: 0" http://localhost:8080/api/products
curl -H "X-Migration-Phase: 1" http://localhost:8080/api/products
curl -H "X-Migration-Phase: 2" http://localhost:8080/api/subscriptions?email=john.doe@example.com

# Rollback
curl -H "X-Migration-Phase: 1" -H "X-Force-Legacy: true" http://localhost:8080/api/products

# Status
curl http://localhost:8080/migration/status

# Run tests
cd legacy-app && ../mvnw test
cd modern-app && ../mvnw test -Dtest=MigrationParityTest
cd modern-app && ../mvnw test -Dtest=ModuleStructureTest
```