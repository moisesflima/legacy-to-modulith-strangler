# Dependency Versions

> Recorded on: 2024-12-23
> Source: Maven Central, Spring.io, Official project documentation

## Core Framework

| Dependency | Version | Source | Notes |
|------------|---------|--------|-------|
| Java | 21 LTS | Eclipse Temurin | JDK 21.0.2 |
| Maven | 3.9.6 | Apache Maven | Wrapper included |
| Spring Boot | 3.2.5 | Spring.io | Stable, compatible with Modulith 1.2.x |
| Spring Modulith | 1.2.3 | Spring.io | Requires Spring Boot 3.2.x |
| Spring Doc (OpenAPI) | 2.3.0 | Springdoc.org | Spring Boot 3 compatible |

## Database

| Dependency | Version | Source | Notes |
|------------|---------|--------|-------|
| PostgreSQL Driver | 42.7.3 | JDBC | PostgreSQL 16 compatible |
| Flyway | 10.15.0 | FlywayDB | Database migrations |
| Hibernate | 6.4.4.Final | Spring Boot BOM | Via Spring Boot 3.2.5 |

## Testing

| Dependency | Version | Source | Notes |
|------------|---------|--------|-------|
| JUnit Jupiter | 5.10.2 | JUnit.org | Via Spring Boot BOM |
| Testcontainers | 1.19.7 | Testcontainers.org | PostgreSQL module |
| AssertJ | 3.25.3 | AssertJ | Fluent assertions |
| Mockito | 5.11.0 | Mockito | Mocking framework |
| Spring Modulith Test | 1.2.3 | Spring.io | Module verification |

## Build Plugins

| Plugin | Version | Source | Notes |
|--------|---------|--------|-------|
| Maven Compiler | 3.13.0 | Apache | Java 21 |
| Spring Boot Maven | 3.2.5 | Spring.io | Repackage |
| SpotBugs Maven | 4.8.6.0 | SpotBugs | Static analysis |
| Checkstyle Maven | 3.3.1 | Checkstyle | Code style |
| JaCoCo Maven | 0.8.11 | JaCoCo | Coverage |
| Failsafe | 3.2.5 | Apache | Integration tests |

## Infrastructure

| Component | Version | Source | Notes |
|-----------|---------|--------|-------|
| PostgreSQL | 16-alpine | Docker Hub | Both legacy & modern DBs |
| nginx | alpine | Docker Hub | Strangler proxy |
| Kind | v0.23.0 | Kubernetes | For Project C (GitOps) |
| Argo CD | v2.9.0 | Argo Project | GitOps reconciliation |

## Compatibility Matrix

```
Java 21
  └── Spring Boot 3.2.x
        ├── Spring Modulith 1.2.x ✓
        ├── Spring Data JPA 3.2.x ✓
        ├── Spring Web 3.2.x ✓
        ├── Spring Test 3.2.x ✓
        └── Spring Actuator 3.2.x ✓

Testcontainers 1.19.x
  └── PostgreSQL 16 ✓
  └── JUnit Jupiter 5.10.x ✓

Spring Doc 2.3.x
  └── Spring Boot 3.2.x ✓
  └── OpenAPI 3.1 ✓
```

## Version Selection Rationale

### Spring Boot 3.2.5 (not 3.3.x)
- Spring Modulith 1.2.x requires Spring Boot 3.2.x
- 3.3.x support added in Modulith 1.3.x (not yet stable at time of recording)
- 3.2.5 is the latest stable in 3.2 line with security patches

### Spring Modulith 1.2.3
- Latest stable compatible with Spring Boot 3.2.x
- Provides `ApplicationModules.verify()` for architecture enforcement
- Includes documentation generation (PlantUML)

### PostgreSQL 16
- Current LTS version (supported until Nov 2028)
- Compatible with Testcontainers PostgreSQL module
- JSONB, UUID, and modern indexing features

### Testcontainers 1.19.7
- Latest stable with good Spring Boot 3 integration
- PostgreSQL module tested with PostgreSQL 16
- Ryuk container for cleanup works reliably

## Update Policy

| Category | Frequency | Process |
|----------|-----------|---------|
| Security patches (CVEs) | Immediate | Dependabot PRs, manual verification |
| Minor versions (patch) | Monthly | Dependabot grouped PRs, CI validation |
| Major versions | Quarterly | Manual evaluation, compatibility testing |
| Spring Boot minor | Per release line | Test with Modulith compatibility matrix |

## Known Constraints

1. **Spring Modulith + Spring Boot**: Must match compatibility matrix
   - Modulith 1.2.x → Spring Boot 3.2.x only
   - Modulith 1.3.x → Spring Boot 3.3.x (when stable)

2. **Testcontainers + Docker**: Requires Docker daemon
   - CI uses Docker-in-Docker or host Docker socket
   - Local development needs Docker Desktop/Engine

3. **JaCoCo + Java 21**: Version 0.8.11+ required
   - Older versions don't support class file format 65

4. **SpotBugs + Java 21**: Version 4.8.0+ required
   - Analyzes bytecode for bug patterns

## Verification Commands

```bash
# Check Java version
java -version
# openjdk version "21.0.2" 2024-01-16 LTS

# Check Maven version
./mvnw -version
# Apache Maven 3.9.6

# Check Spring Boot version in project
./mvnw help:evaluate -Dexpression=spring-boot.version -q -DforceStdout

# Check Modulith version
./mvnw help:evaluate -Dexpression=spring-modulith.version -q -DforceStdout

# Verify all dependencies resolve
./mvnw dependency:resolve -q

# Check for vulnerability (OWASP)
./mvnw org.owasp:dependency-check-maven:check
```