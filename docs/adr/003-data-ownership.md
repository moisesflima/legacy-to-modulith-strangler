# ADR 003: Data Ownership and Migration Strategy

## Status
Accepted

## Context
During the Strangler Fig migration, we have two databases:
- **Legacy database**: `legacy_db` with tables `products`, `subscriptions`
- **Modern database**: `modern_db` with tables `catalog_products`, `subscription_subscriptions`, `billing_records`

We need a clear strategy for data ownership, migration, and synchronization.

## Decision

### Principle: Single Writer per Entity per Phase

At any given migration phase, **exactly one system owns writes** for each entity:

| Phase | Products | Subscriptions | Billing |
|-------|----------|---------------|---------|
| 0 (Baseline) | Legacy | Legacy | N/A |
| 1 (Catalog Reads) | Legacy | Legacy | N/A |
| 2 (Subscription Reads) | Legacy | Legacy | Modern |
| 3 (Full - Future) | Modern | Modern | Modern |

### Data Migration Strategy

#### 1. Initial Backfill (One-time)
- Run before Phase 1
- Copy all data from legacy → modern using deterministic UUIDs
- Verify with checksum/logical comparison (not just row counts)
- Seed data uses fixed UUIDs for reproducible tests

#### 2. Dual-Write Period (Not Used in MVP)
- **Rejected** for MVP due to complexity and consistency risks
- Would require distributed transactions or saga pattern
- Adds significant operational burden

#### 3. Cutover with Verification
- At each phase transition, run verification suite
- Compare API responses for identical requests
- Only proceed when parity is confirmed

### Data Ownership Rules

#### Products (catalog_products)
- **Owner**: Legacy (Phases 0-2), Modern (Phase 3+)
- **Modern reads**: Allowed in Phase 1+ (read-only access)
- **Sync direction**: Legacy → Modern (one-way during migration)
- **Conflict resolution**: Legacy wins during coexistence

#### Subscriptions (subscription_subscriptions)
- **Owner**: Legacy (Phases 0-2), Modern (Phase 3+)
- **Modern reads**: Allowed in Phase 2+ (read-only access)
- **Modern writes**: Billing records only (derived from subscription events)
- **Sync direction**: Legacy → Modern (one-way during migration)

#### Billing (billing_records)
- **Owner**: Modern only (created in Phase 2+)
- **No legacy equivalent**: New capability in modern system
- **Source**: Subscription events from modern subscriptions module

### Verification Strategy

#### Logical Checksum (Not Row Count)
```sql
-- Example: Verify product data integrity
SELECT
    md5(string_agg(id::text || name || price::text || category || sku, '' ORDER BY id))
FROM catalog_products;
```

Compare between legacy and modern after backfill.

#### API Response Parity
- Characterization tests capture exact JSON responses from legacy
- Same tests run against modern via proxy
- Field-by-field comparison for public API contracts

#### Referential Integrity
- Verify all subscription.product_id values exist in catalog_products
- Verify all billing_record.subscription_id values exist in subscription_subscriptions

### Rollback Procedure

If issues detected after phase transition:

1. **Immediate**: Change proxy routing header/flag back to previous phase
2. **Data**: No rollback needed - legacy database unchanged (single writer)
3. **Verification**: Re-run characterization suite against legacy
4. **Investigation**: Analyze discrepancy in modern system
5. **Fix**: Apply fix in modern, re-verify, then re-attempt cutover

### Data Cleanup (Post-Migration)

After full migration (Phase 3) and stabilization period:

1. **Legacy database**: Archive and decommission
2. **Dual-write code**: Remove from modern (if any was added)
3. **Proxy**: Remove or repurpose
4. **Documentation**: Update architecture diagrams

## Consequences

### Positive
- **Zero data loss risk**: Legacy database never modified by modern during migration
- **Instant rollback**: Routing change only, no data migration reversal needed
- **Clear ownership**: No ambiguity about which system is authoritative
- **Verifiable**: Checksums and API parity provide objective criteria

### Negative
- **Stale reads possible**: Modern reads might be slightly behind legacy writes
- **No real-time sync**: Changes in legacy not immediately visible in modern
- **Storage cost**: Two databases during migration period

### Mitigations
- **Read staleness**: Acceptable for catalog/subscription reads (eventual consistency)
- **Sync frequency**: Document expected lag (seconds to minutes depending on CDC)
- **Monitoring**: Alert on replication lag if using CDC in future phases

## Alternatives Considered

### Dual-Write with Reconciliation
- **Rejected**: High complexity, risk of split-brain, requires saga orchestration
- **When to reconsider**: If Phase 3 requires zero-downtime cutover with active writes

### CDC (Change Data Capture)
- **Considered for Phase 3**: Debezium + Kafka for real-time sync
- **Out of scope for MVP**: Adds infrastructure complexity
- **Future enhancement**: Document in migration playbook

### Shared Database
- **Rejected**: Violates module independence, creates coupling through schema
- **Anti-pattern**: Shared database = distributed monolith

## Migration Playbook Reference
See `docs/migration-playbook.md` for step-by-step execution guide.

## References
- [Strangler Fig Data Migration](https://martinfowler.com/bliki/StranglerFigApplication.html#data-migration)
- [Single Writer Principle](https://www.enterpriseintegrationpatterns.com/patterns/messaging/SingleWriterPrinciple.html)
- [Database Migration Patterns](https://www.dbmaestro.com/blog/database-migration-patterns/)