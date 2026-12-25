# ADR 002: Spring Modulith vs Microservices

## Status
Accepted

## Context
After extracting the catalog and subscription functionality from the legacy monolith, we need to decide on the architectural style for the new system:

1. **Microservices**: Separate deployable services for catalog, subscriptions, billing
2. **Modulith (Spring Modulith)**: Single deployable unit with enforced module boundaries

## Decision
We choose **Spring Modulith** for the modernized system.

## Rationale

### Operational Simplicity
- **Single deployment unit**: One JAR, one process, one health endpoint
- **No distributed system complexity**: No network partitions, no service discovery, no circuit breakers
- **Simpler observability**: Single trace context, unified logging, simple metrics
- **Easier debugging**: All modules in one JVM, can set breakpoints across boundaries

### Team & Organization Alignment
- **Single team ownership**: One team can own the entire modulith
- **No cross-team coordination**: No API versioning negotiations, no contract testing between teams
- **Faster onboarding**: New developers understand the whole system quickly

### Technical Benefits
- **Enforced boundaries**: Spring Modulith verifies module dependencies at build/test time
- **Refactor-friendly**: Can restructure modules without changing deployment topology
- **Transaction simplicity**: Can use local transactions across modules when needed (with care)
- **Performance**: In-process calls are orders of magnitude faster than network calls
- **Testing**: Integration tests run fast without Testcontainers for every service

### Migration Context
- The legacy system was a **modular monolith gone wrong** (coupled services in one codebase)
- Spring Modulith gives us **modularity without distribution**
- We can extract to microservices later **if and when** organizational/technical drivers require it
- This is a **modernization**, not a decomposition exercise

## Consequences

### Positive
- **Build-time architecture verification**: `ApplicationModules.verify()` catches boundary violations
- **Documentation generation**: Automatic PlantUML diagrams from module structure
- **Event-driven within JVM**: Spring's `ApplicationEventPublisher` for module communication
- **Explicit APIs**: Modules expose only their `api` packages, internals are encapsulated
- **Gradual extraction path**: Can extract a module to a microservice later without rewriting

### Negative
- **Single point of failure**: One crash affects all modules (mitigated by robust testing)
- **Scaling**: Must scale entire application, not individual modules
- **Technology lock-in**: All modules share Java version, Spring Boot version, dependencies
- **Deployment coupling**: Change to any module requires full redeploy

### Mitigations
- Health checks and readiness probes per module via Actuator
- Module-specific metrics and tracing tags
- CI/CD pipeline can run module-specific tests in parallel
- Clear extraction criteria documented for future microservice migration

## When to Extract to Microservices

Extract a module to a microservice **only when**:

1. **Team scaling**: Different teams need independent deploy cycles
2. **Scale requirements**: One module has vastly different resource needs (CPU, memory, GPU)
3. **Technology diversity**: Module needs different language/runtime (e.g., ML in Python)
4. **Regulatory isolation**: Data residency or compliance requires physical separation
5. **Failure isolation**: Business-critical module needs independent availability SLA

## Module Structure

```
modern-app/
├── catalog/           # Product catalog management
│   ├── api/           # Public API (ProductDto, CatalogController)
│   ├── domain/        # Product entity
│   ├── repository/    # ProductRepository
│   ├── service/       # CatalogService
│   └── events/        # ProductCreated, ProductUpdated, ProductDeactivated
├── subscriptions/     # Subscription management
│   ├── api/           # Public API (SubscriptionDto, SubscriptionController)
│   ├── domain/        # Subscription entity
│   ├── repository/    # SubscriptionRepository
│   ├── service/       # SubscriptionService
│   └── events/        # SubscriptionCreated, Cancelled, Paused, Resumed
├── billing/           # Billing simulation
│   ├── api/           # Public API (BillingController)
│   ├── domain/        # BillingRecord entity
│   ├── repository/    # BillingRecordRepository
│   ├── service/       # BillingService, BillingEventListener
│   └── events/        # BillingCreated, Processed, Failed
└── shared/            # Common types (minimal)
    ├── api/           # Shared DTOs if needed
    └── events/        # Shared event base classes
```

## Dependency Rules (Enforced by Spring Modulith)

```
catalog ──────► (no dependencies)
    │
    ▼
subscriptions ──► catalog (reads product info via CatalogService)
    │
    ▼
billing ───────► subscriptions (listens to subscription events)
```

## Verification

```java
@Test
void shouldVerifyModuleStructure() {
    ApplicationModules modules = ApplicationModules.of(ModernApplication.class);
    modules.verify(); // Fails build if boundaries violated
}
```

## References
- [Spring Modulith Reference Documentation](https://docs.spring.io/spring-modulith/reference/index.html)
- [Modulith vs Microservices - Spring Blog](https://spring.io/blog/2023/02/23/moduliths-vs-microservices)
- [Architecture Verification](https://docs.spring.io/spring-modulith/reference/verification.html)
- [Module Documentation](https://docs.spring.io/spring-modulith/reference/documentation.html)