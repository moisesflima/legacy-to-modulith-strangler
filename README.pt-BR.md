# Legacy to Modulith Strangler Fig (PT-BR)

> **Modernização incremental de uma API legada de catálogo e assinaturas usando testes de caracterização, roteamento Strangler Fig e limites do Spring Modulith.**

## Problema

Organizações com monólitos legados enfrentam o desafio de modernizar sem interromper clientes existentes. Um "big bang rewrite" é arriscado—tempo de inatividade prolongado, potencial de perda de dados e implantação tudo-ou-nada. Este POC demonstra uma **migração segura e incremental** usando o padrão Strangler Fig com Spring Modulith para governança arquitetural.

**Cenário Sintético**: Uma API de catálogo e assinaturas (produtos, categorias, assinaturas de clientes) rodando em uma aplicação Spring Boot intencionalmente acoplada. Modernizamos o módulo de catálogo primeiro, roteando tráfego de leitura através de um proxy nginx enquanto preservamos o sistema legado como fallback.

## Arquitetura em Resumo

```
┌─────────────────────────────────────────────────────────────────┐
│                    Strangler Proxy (nginx:8080)                 │
│  Roteia tráfego baseado no header X-Migration-Phase            │
└────────────────────────────┬────────────────────────────────────┘
                             │
        ┌────────────────────┼────────────────────┐
        ▼                    ▼                    ▼
┌───────────────┐    ┌───────────────┐    ┌───────────────┐
│  Legacy App   │    │  Modern App   │    │  Bancos de    │
│  (porta 8081) │    │  (porta 8082) │    │  Dados        │
│               │    │               │    │               │
│ Monolítico    │    │ Spring        │    │ legacy_db     │
│ Catálogo + Sub│    │ Modulith:     │    │ modern_db     │
│ Single Writer │    │ • catalog     │    │               │
│               │    │ • subscriptions│   │ Schemas       │
│ PostgreSQL    │    │ • billing     │    │ separados por │
└───────────────┘    └───────────────┘    │ módulo        │
                                           └───────────────┘
```

### Fases de Migração

| Fase | Leitura Catálogo | Escrita Catálogo | Leitura Sub | Escrita Sub | Billing |
|------|------------------|------------------|-------------|-------------|---------|
| 0 (Baseline) | Legacy | Legacy | Legacy | Legacy | N/A |
| 1 | **Modern** | Legacy | Legacy | Legacy | N/A |
| 2 | **Modern** | Legacy | **Modern** | Legacy | Modern |
| 3 (Futuro) | **Modern** | **Modern** | **Modern** | **Modern** | Modern |

### Capacidades Demonstradas

- ✅ **Testes de Caracterização**: Capturam comportamento exato do legado antes da migração
- ✅ **Proxy Strangler Fig**: Roteamento determinístico e reversível via nginx
- ✅ **Spring Modulith**: Limites de módulo forçados com verificação em tempo de build
- ✅ **Migração de Dados**: Backfill idempotente com verificação por checksum lógico
- ✅ **Rollback**: Troca instantânea de tráfego via header, zero perda de dados
- ✅ **Paridade de API**: Comparação automatizada de respostas legacy vs modern

## Trade-offs e ADRs

| ADR | Decisão | Racional |
|-----|---------|----------|
| [001](docs/adr/001-strangler-vs-big-bang.md) | Strangler Fig sobre Big Bang | Zero-downtime, reversível, validação incremental |
| [002](docs/adr/002-modulith-vs-microservices.md) | Spring Modulith sobre Microserviços | Simplicidade operacional, single deployable, limites forçados |
| [003](docs/adr/003-data-ownership.md) | Single Writer por Fase | Sem complexidade de dual-write, rollback instantâneo, ownership claro |

## Início Rápido

### Pré-requisitos

- Java 21
- Maven 3.9+
- Docker & Docker Compose v2
- 4GB+ RAM para containers

### Iniciar a Demo

```bash
# Clone e entre
git clone <este-repo>
cd legacy-to-modulith-strangler

# Inicie todos os serviços
docker-compose up -d

# Aguarde health checks (30-60s)
docker-compose ps

# Execute demo automatizada
chmod +x scripts/demo.sh
./scripts/demo.sh
```

### Teste Manual de Fases

```bash
# Fase 0: Tudo legacy
curl -H "X-Migration-Phase: 0" http://localhost:8080/api/products

# Fase 1: Leitura catálogo → modern
curl -H "X-Migration-Phase: 1" http://localhost:8080/api/products

# Fase 2: Leitura assinaturas → modern
curl -H "X-Migration-Phase: 2" http://localhost:8080/api/subscriptions?email=john.doe@example.com

# Teste de rollback
curl -H "X-Migration-Phase: 1" -H "X-Force-Legacy: true" http://localhost:8080/api/products

# Status da migração
curl http://localhost:8080/migration/status
```

### Executar Testes

```bash
# Testes de caracterização do legacy
cd legacy-app && ../mvnw verify

# Testes do modern (inclui verificação de módulos)
cd modern-app && ../mvnw verify
```

## Laboratório de Falhas

### Cenário: Backend Moderno Indisponível na Fase 1

```bash
# Simula falha do modern app
docker-compose stop modern-app

# Tráfego roteia automaticamente para legacy (health check do proxy falha)
curl -H "X-Migration-Phase: 1" http://localhost:8080/api/products
# Retorna dados do legacy - zero downtime!

# Restaura modern
docker-compose start modern-app
```

### Cenário: Detecção de Inconsistência de Dados

```bash
# Executa verificação de paridade
cd modern-app && ../mvnw test -Dtest=MigrationParityTest

# Se inconsistência encontrada:
# 1. Proxy faz rollback instantâneo via header X-Force-Legacy
# 2. Banco legacy intocado (single writer)
# 3. Corrige modern, re-verifica, re-tenta cutover
```

### Cenário: Dependência Ilegal de Módulo

```bash
# Adiciona import ilegal no catalog service:
# @Autowired SubscriptionService subscriptionService;

# Executa verificação
cd modern-app && ../mvnw test -Dtest=ModuleStructureTest
# FALHA: "Module 'catalog' must not depend on module 'subscriptions'"
```

## Testes e Qualidade

| Camada | Ferramenta | Cobertura |
|--------|------------|-----------|
| Unit | JUnit 5, Mockito | Lógica de serviço |
| Integração | Testcontainers (PostgreSQL) | Repository, Controller |
| Arquitetura | Spring Modulith `ApplicationModules.verify()` | Limites de módulo |
| Paridade Migração | Testes customizados | Equivalência API Legacy vs Modern |
| Análise Estática | SpotBugs, Checkstyle | Qualidade de código |
| Segurança | OWASP Dependency Check | Vulnerabilidades |

### Pipeline CI

```yaml
# .github/workflows/ci.yml
- Build & Test (Legacy + Modern)
- Análise Estática (SpotBugs, Checkstyle)
- Verificação de Módulos (Spring Modulith)
- Testes de Paridade de Migração
- Verificação Docker Build
- Dependency Check (OWASP)
```

## API e Contratos

### OpenAPI Specs

- Legacy: `http://localhost:8081/swagger-ui.html`
- Modern: `http://localhost:8082/swagger-ui.html`
- Proxy: Roteia para backend apropriado

### Endpoints Principais

```bash
# Produtos (migrados na Fase 1)
GET    /api/products?category=BOOKS
GET    /api/products/{id}
POST   /api/products
PUT    /api/products/{id}
DELETE /api/products/{id}

# Assinaturas (migradas na Fase 2 para leitura)
GET    /api/subscriptions?email=...
GET    /api/subscriptions/{id}
POST   /api/subscriptions
POST   /api/subscriptions/{id}/cancel
POST   /api/subscriptions/{id}/pause
POST   /api/subscriptions/{id}/resume

# Billing (Apenas Modern)
GET    /api/billing?email=...
GET    /api/billing/pending
POST   /api/billing/{id}/process

# Status Migração
GET    /migration/status
```

### Exemplos de Requisições

```bash
# Criar produto
curl -X POST -H "Content-Type: application/json" \
  -d '{"name":"Novo Livro","price":39.99,"category":"BOOKS","sku":"BOOK-NEW-001","stockQuantity":50}' \
  http://localhost:8080/api/products

# Criar assinatura
curl -X POST -H "Content-Type: application/json" \
  -d '{"customerEmail":"user@example.com","customerName":"User","productId":"a0eebc99-9c0b-4ef8-bb6d-6bb9bd380a11","billingCycleDay":1}' \
  http://localhost:8080/api/subscriptions
```

## Limitações Conhecidas e Próximos Passos

### Limitações Atuais

1. **Escrita de Assinaturas**: Ainda no legacy (Fase 2 migra apenas leituras)
2. **Sem CDC**: Sync de dados é backfill único; sync real-time precisaria Debezium
3. **Single-Region**: Sem demonstração multi-region
4. **Sem Auth**: API desprotegida para simplicidade da demo
5. **Billing Simulator**: Sem integração de pagamento real

### Melhorias Futuras

- [ ] Fase 3: Migração completa de escritas de assinaturas
- [ ] CDC com Debezium para sync real-time de dados
- [ ] Receitas OpenRewrite para transformação automatizada de código legacy
- [ ] Deploy canary com roteamento ponderado
- [ ] Observabilidade: Distributed tracing (Jaeger), métricas customizadas
- [ ] Segurança: OAuth2/OIDC, integração API gateway
- [ ] Performance: Testes de carga, tuning de connection pooling

## Estrutura do Projeto

```
legacy-to-modulith-strangler/
├── legacy-app/              # Monólito legacy (Spring Boot)
│   ├── src/main/java/...    # CatalogService acoplado
│   ├── src/test/...         # Testes de caracterização
│   └── Dockerfile
├── modern-app/              # Modulith moderno (Spring Boot + Modulith)
│   ├── src/main/java/...
│   │   ├── catalog/         # Módulo: produtos
│   │   ├── subscriptions/   # Módulo: assinaturas
│   │   ├── billing/         # Módulo: simulação billing
│   │   └── shared/          # Tipos compartilhados
│   ├── src/test/...         # Testes de módulo + paridade
│   └── Dockerfile
├── strangler-proxy/         # Configuração nginx
├── scripts/                 # demo.sh, cleanup.sh
├── docs/
│   ├── architecture.md      # Diagramas C4 + sequence
│   ├── adr/                 # Architecture Decision Records
│   ├── versions.md          # Versões de dependências
│   └── validation.md        # Guia de validação
├── compose.yaml             # Docker Compose
├── pom.xml                  # Parent Maven POM
└── README.md
```

## Licença

Licença MIT - veja [LICENSE](LICENSE)

---

*Construído como parte da série POCs do Portfólio de Arquitetura Volume 2.*