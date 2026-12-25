# ADR 001: Strangler Fig vs Big Bang Migration

## Status
Accepted

## Context
We need to modernize a legacy catalog-and-subscription API. Two main approaches exist:

1. **Big Bang**: Build the new system completely, then cut over in a single deployment
2. **Strangler Fig**: Incrementally route specific functionality to the new system while keeping the old system running

## Decision
We choose the **Strangler Fig pattern** for the following reasons:

### Risk Reduction
- **Zero-downtime migration**: Legacy system remains operational throughout
- **Rollback capability**: Can instantly route traffic back to legacy if issues arise
- **Incremental validation**: Each migrated endpoint can be verified against production traffic

### Business Continuity
- No "flag day" where both systems must be perfect simultaneously
- Stakeholders see progress continuously rather than waiting for a big reveal
- Allows parallel development without blocking legacy bug fixes

### Technical Benefits
- Characterisation tests capture exact legacy behavior before migration
- Data migration can be validated incrementally (backfill → verify → cutover)
- Module boundaries in the new system can be validated independently

## Consequences

### Positive
- **Reversible**: Every routing change can be undone in seconds
- **Observable**: Can compare legacy vs modern responses for identical requests
- **Safe**: No single point of failure during migration
- **Measurable**: Migration progress tracked per endpoint

### Negative
- **Complexity**: Requires proxy/routing infrastructure
- **Dual maintenance**: Both systems run simultaneously during migration
- **Data sync**: Must handle data consistency between two databases
- **Latency**: Proxy adds a network hop (minimal with local nginx)

### Mitigations
- Proxy implemented as lightweight nginx with deterministic routing rules
- Single-writer principle: only one system writes to each entity at any phase
- Migration playbook documents exact phases, rollback procedures, and success criteria
- Characterization tests ensure behavioral parity before each cutover

## Implementation Notes

### Phase 0 (Current State)
- All traffic → Legacy
- Modern app deployed but receiving no production traffic
- Characterization tests running against legacy

### Phase 1 (Catalog Reads)
- GET /api/products* → Modern
- All other endpoints → Legacy
- Single writer: Legacy owns all writes

### Phase 2 (Subscription Reads - Optional)
- GET /api/subscriptions* → Modern
- POST/PUT/DELETE /api/subscriptions* → Legacy
- Single writer: Legacy owns subscription writes

### Phase 3 (Full Migration - Future)
- All catalog writes → Modern
- All subscription writes → Modern
- Legacy decommissioned

## Alternatives Considered

### Big Bang Migration
- Rejected due to high risk of extended downtime and rollback difficulty
- Would require feature freeze during migration period

### Database-First Migration (Expand/Contract)
- Rejected because schema changes in legacy would be too invasive
- Legacy schema intentionally kept stable to minimize risk

### CDC (Change Data Capture)
- Considered for Phase 3 but out of scope for MVP
- Adds operational complexity not justified for this scope

## References
- [Strangler Fig Pattern - Martin Fowler](https://martinfowler.com/bliki/StranglerFigApplication.html)
- [Microsoft Cloud Adoption Framework - Strangler Fig](https://learn.microsoft.com/en-us/azure/architecture/patterns/strangler-fig)
- Spring Modulith documentation for module boundary enforcement