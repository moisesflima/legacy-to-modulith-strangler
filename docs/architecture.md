# Architecture Documentation

## System Context (C4 Level 1)

```mermaid
C4Context
title System Context - Legacy to Modulith Strangler Fig

Person(customer, "Customer", "External user of the catalog and subscription API")
Person(admin, "Administrator", "Manages products and monitors system")

System_Boundary(strangler, "Strangler Fig System") {
    System(proxy, "Strangler Proxy (nginx)", "Routes traffic between legacy and modern based on migration phase")
    System(legacy, "Legacy App", "Spring Boot monolith - current production system")
    System(modern, "Modern App", "Spring Boot + Spring Modulith - new modular system")
}

SystemDb(legacyDb, "Legacy PostgreSQL", "Products & Subscriptions tables")
SystemDb(modernDb, "Modern PostgreSQL", "Catalog Products, Subscriptions, Billing tables")

Rel(customer, proxy, "HTTPS/REST", "API calls")
Rel(admin, proxy, "HTTPS/REST", "API calls")
Rel(proxy, legacy, "HTTP/REST", "Phase-dependent routing")
Rel(proxy, modern, "HTTP/REST", "Phase-dependent routing")
Rel(legacy, legacyDb, "JDBC", "Read/Write")
Rel(modern, modernDb, "JDBC", "Read/Write")
```

## Container Diagram (C4 Level 2)

```mermaid
C4Container
title Container Diagram - Legacy to Modulith Strangler Fig

Container(proxy, "Strangler Proxy", "nginx", "Phase-based routing, health checks, migration status")
Container(legacy, "Legacy App", "Spring Boot 3.2, Java 21", "Monolithic catalog & subscription API")
Container(modern, "Modern App", "Spring Boot 3.2, Spring Modulith 1.2, Java 21", "Modular catalog, subscriptions, billing")

ContainerDb(legacyDb, "Legacy DB", "PostgreSQL 16", "products, subscriptions tables")
ContainerDb(modernDb, "Modern DB", "PostgreSQL 16", "catalog_products, subscription_subscriptions, billing_records")

Rel(proxy, legacy, "HTTP/REST", "Routes per migration phase")
Rel(proxy, modern, "HTTP/REST", "Routes per migration phase")
Rel(legacy, legacyDb, "JDBC/Hibernate", "Read/Write")
Rel(modern, modernDb, "JDBC/Hibernate", "Read/Write")
```

## Component Diagram - Modern App (C4 Level 3)

```mermaid
C4Component
title Component Diagram - Modern App (Spring Modulith)

Container_Boundary(modern, "Modern App") {
    Component(catalogApi, "Catalog API", "Spring MVC", "REST endpoints for products")
    Component(catalogService, "Catalog Service", "Spring Service", "Business logic for products")
    Component(catalogRepo, "Product Repository", "Spring Data JPA", "Data access for products")

    Component(subApi, "Subscription API", "Spring MVC", "REST endpoints for subscriptions")
    Component(subService, "Subscription Service", "Spring Service", "Business logic for subscriptions")
    Component(subRepo, "Subscription Repository", "Spring Data JPA", "Data access for subscriptions")

    Component(billingApi, "Billing API", "Spring MVC", "REST endpoints for billing")
    Component(billingService, "Billing Service", "Spring Service", "Billing simulation logic")
    Component(billingRepo, "Billing Repository", "Spring Data JPA", "Data access for billing")
    Component(billingListener, "Billing Event Listener", "Spring Modulith Events", "Handles subscription events")

    Component(modulithVerify, "Module Verification", "Spring Modulith", "Enforces architectural boundaries")
}

ContainerDb(modernDb, "Modern DB", "PostgreSQL 16", "Module-owned tables")

Rel(catalogApi, catalogService, "Calls")
Rel(catalogService, catalogRepo, "Uses")
Rel(catalogRepo, modernDb, "Reads/Writes catalog_products")

Rel(subApi, subService, "Calls")
Rel(subService, subRepo, "Uses")
Rel(subService, catalogService, "Validates product (cross-module)")
Rel(subRepo, modernDb, "Reads/Writes subscription_subscriptions")

Rel(billingApi, billingService, "Calls")
Rel(billingService, billingRepo, "Uses")
Rel(billingListener, subService, "Listens to events")
Rel(billingRepo, modernDb, "Reads/Writes billing_records")

Rel(modulithVerify, catalogApi, "Verifies")
Rel(modulithVerify, subApi, "Verifies")
Rel(modulithVerify, billingApi, "Verifies")
```

## Sequence Diagrams

### Phase 0: All Traffic to Legacy

```mermaid
sequenceDiagram
    participant Client
    participant Proxy
    participant Legacy
    participant LegacyDB

    Client->>Proxy: GET /api/products
    Proxy->>Legacy: GET /api/products (phase=0)
    Legacy->>LegacyDB: SELECT * FROM products WHERE is_active=true
    LegacyDB-->>Legacy: Product rows
    Legacy-->>Proxy: JSON response
    Proxy-->>Client: JSON response (X-Backend-Used: legacy)
```

### Phase 1: Catalog Reads to Modern

```mermaid
sequenceDiagram
    participant Client
    participant Proxy
    participant Modern
    participant ModernDB

    Client->>Proxy: GET /api/products
    Proxy->>Modern: GET /api/products (phase=1)
    Modern->>ModernDB: SELECT * FROM catalog_products WHERE is_active=true
    ModernDB-->>Modern: Product rows
    Modern-->>Proxy: JSON response
    Proxy-->>Client: JSON response (X-Backend-Used: modern)

    Note over Client,Modern: Subscriptions still route to Legacy
    Client->>Proxy: GET /api/subscriptions?email=john@example.com
    Proxy->>Legacy: GET /api/subscriptions (phase=1)
```

### Phase 2: Subscription Reads to Modern

```mermaid
sequenceDiagram
    participant Client
    participant Proxy
    participant Modern
    participant ModernDB

    Client->>Proxy: GET /api/subscriptions?email=john@example.com
    Proxy->>Modern: GET /api/subscriptions (phase=2)
    Modern->>ModernDB: SELECT * FROM subscription_subscriptions WHERE customer_email=?
    ModernDB-->>Modern: Subscription rows
    Modern-->>Proxy: JSON response
    Proxy-->>Client: JSON response (X-Backend-Used: modern)

    Note over Client,Modern: Writes still go to Legacy
    Client->>Proxy: POST /api/subscriptions
    Proxy->>Legacy: POST /api/subscriptions (phase=2)
```

### Cross-Module Event Flow (Modern App)

```mermaid
sequenceDiagram
    participant Client
    participant SubAPI
    participant SubService
    participant CatalogService
    participant SubRepo
    participant EventBus
    participant BillingListener
    participant BillingService
    participant BillingRepo

    Client->>SubAPI: POST /api/subscriptions {productId: "xyz"}
    SubAPI->>SubService: createSubscription(...)
    SubService->>CatalogService: findProductById(productId)
    CatalogService-->>SubService: ProductDto (validates active)
    SubService->>SubRepo: save(Subscription)
    SubRepo-->>SubService: Saved Subscription
    SubService->>EventBus: publish(SubscriptionCreated)
    EventBus->>BillingListener: onSubscriptionCreated(event)
    BillingListener->>BillingService: handleSubscriptionCreated(event)
    BillingService->>BillingRepo: createBillingRecord(...)
    BillingRepo-->>BillingService: BillingRecord
    SubService-->>SubAPI: Subscription
    SubAPI-->>Client: 201 Created
```

## Module Dependencies (Spring Modulith)

```
┌─────────────────────────────────────────────────────────────┐
│                    modern-app (Single Deployable)           │
├──────────────────┬──────────────────────┬────────────────────┤
│     catalog      │    subscriptions     │      billing       │
│  (no deps)       │  depends on catalog  │ depends on subs    │
├──────────────────┼──────────────────────┼────────────────────┤
│ api, domain,     │ api, domain,         │ api, domain,       │
│ repo, service,   │ repo, service,       │ repo, service,     │
│ events           │ events               │ events, listener   │
└──────────────────┴──────────────────────┴────────────────────┘
```

### Verification Rules
- `catalog` must not depend on `subscriptions` or `billing`
- `subscriptions` must depend on `catalog` (for product validation)
- `subscriptions` must not depend on `billing`
- `billing` must depend on `subscriptions` (for event handling)
- All dependencies must be through **public API packages** only

## Data Flow

### Migration Phase 0 → 1 (Catalog Cutover)

```
Legacy DB (products)  ──backfill──►  Modern DB (catalog_products)
     │                                    │
     │  Phase 0: Read/Write               │  Phase 1: Read-only
     ▼                                    ▼
  Legacy App                         Modern App
     │                                    │
     └──────────────┬─────────────────────┘
                    ▼
             Strangler Proxy
                    │
        ┌───────────┴───────────┐
        ▼                       ▼
   Phase 0: All           Phase 1: GET /api/products*
   traffic → Legacy              → Modern
```

### Referential Integrity

```
catalog_products (id, sku, name, price, category, is_active)
       ▲
       │ product_id (UUID, no FK for module independence)
       │
subscription_subscriptions (id, customer_email, product_id, monthly_price, status)
       ▲
       │ subscription_id (UUID)
       │
billing_records (id, subscription_id, customer_email, product_id, amount, status)
```

## Deployment Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                    Docker Network                            │
├──────────────┬──────────────┬──────────────┬────────────────┤
│  nginx:8080  │ legacy:8081  │ modern:8082  │ postgres:5432  │
│  (proxy)     │  (legacy)    │  (modern)    │  (legacy_db)   │
├──────────────┼──────────────┼──────────────┼────────────────┤
│              │              │              │ postgres:5433  │
│              │              │              │  (modern_db)   │
└──────────────┴──────────────┴──────────────┴────────────────┘
```

## Migration Phases Summary

| Phase | Proxy Config | Catalog Reads | Catalog Writes | Sub Reads | Sub Writes | Billing |
|-------|-------------|---------------|----------------|-----------|------------|---------|
| 0     | `phase=0`   | Legacy        | Legacy         | Legacy    | Legacy     | N/A     |
| 1     | `phase=1`   | **Modern**    | Legacy         | Legacy    | Legacy     | N/A     |
| 2     | `phase=2`   | **Modern**    | Legacy         | **Modern**| Legacy     | Modern  |
| 3*    | `phase=3`   | **Modern**    | **Modern**     | **Modern**| **Modern** | Modern  |

*Phase 3 is future work (full migration)

## Observability

### Correlation IDs
- All requests include `X-B3-TraceId` and `X-B3-SpanId` headers
- Propagated through proxy → backend → database
- Logs include correlation ID for traceability

### Metrics
- Spring Actuator + Micrometer + Prometheus
- Per-module metrics tagged with `module=catalog|subscriptions|billing`
- HTTP latency, error rates, JVM metrics

### Health Checks
- `/actuator/health` on each backend
- Proxy aggregates health for load balancer
- Readiness probes distinguish between "starting" and "ready"

## Security Considerations

- All inter-service communication within Docker network (no external exposure)
- Databases not exposed outside Docker network
- Actuator endpoints protected by Spring Security (production profile)
- Non-root containers, read-only filesystems where possible
- Security headers in nginx proxy

## Disaster Recovery

- **RPO**: 0 (synchronous replication not used, but single-writer eliminates split-brain)
- **RTO**: < 5 minutes (proxy reroute + container restart)
- **Backup**: Daily PostgreSQL dumps for both databases
- **Rollback**: Instant via proxy configuration change