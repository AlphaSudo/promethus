# Project Prometheus — Banking Platform (v1)

Production-grade fintech platform showcasing **hexagonal architecture**, **event sourcing**, and an opinionated **Kubernetes-first** developer experience.

> **Not production-ready**: this is a learning/portfolio platform. It is not security-audited and must not be used to process real money.

---

## 📖 Table of Contents

- [Quickstart](#-quickstart)
- [Philosophy](#-philosophy)
- [Architecture Overview](#-architecture-overview)
- [Technology Stack](#-technology-stack)
- [Design Patterns](#-design-patterns)
- [Security Architecture](#-security-architecture)
- [Infrastructure Decisions](#-infrastructure-decisions)
- [Project Structure](#-project-structure)
- [Further Reading](#-further-reading)
- [License](#-license)

---

## 🚀 Quickstart

### Option A (recommended on Windows): K3s in WSL2 + Tilt on Windows

1. **Start PowerShell as Administrator**.
2. **Connect Windows `kubectl`/Tilt to K3s (WSL2)**:

```powershell
.\scripts\k3s-connect.ps1
```

3. **Start the backend via Tilt**:

```powershell
tilt up --stream=true
```

4. **Run the dashboard (separate terminal)**:

```powershell
cd dashboard
Copy-Item .env.example .env
npm install
npm run dev
```

### Option B: Local k3d cluster

If you prefer **k3d** instead of WSL2 K3s, use:

```powershell
.\infrastructure\local\setup-local.ps1
tilt up --stream=true
```

### Secrets and env files

- **Do not commit** `.env` files. This repo includes `dashboard/.env.example`; copy it to `dashboard/.env` and fill in your local values.
- If you previously cloned an older version, **rotate any leaked client secrets** immediately.

---

## 🧠 Philosophy

### The Real Reason for Microservices

> **"The biggest secret in software architecture is that Microservices were not invented to make code run faster; they were invented to make teams move faster."**

This project starts as a **Modular Monolith** and strategically extracts services only when there's a clear organizational or scaling benefit—not because microservices are "cool."

| Phase | Architecture | Why |
|-------|--------------|-----|
| **Phase 1** | Modular Monolith | Single developer. No coordination overhead needed. |
| **Phase 2** | Strategic Extraction | Ledger extracted (different scaling needs), Payments extracted (rapid iteration). Cards stays coupled. |

### Key Insight

Services are extracted based on:
- **Different scaling requirements** (Ledger: write-heavy vs read-heavy)
- **Team autonomy needs** (Payments team needs to iterate independently)
- **NOT extracted** when coupling is beneficial (Cards + Identity = same team, same lifecycle)

---

## 🏗️ Architecture Overview

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                         HEXAGONAL ARCHITECTURE                               │
│                      (Ports and Adapters Pattern)                            │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                              │
│   ┌──────────────────────────────────────────────────────────────────────┐  │
│   │                       DRIVING ADAPTERS (Input)                        │  │
│   │   REST API │ gRPC │ Kafka Consumer │ CLI │ WebSocket                 │  │
│   └──────────────────────────────────────────────────────────────────────┘  │
│                                    │                                         │
│                                    ▼                                         │
│   ┌──────────────────────────────────────────────────────────────────────┐  │
│   │                        APPLICATION LAYER                              │  │
│   │   Use Cases │ Input Ports │ Command Handlers │ Query Handlers        │  │
│   └──────────────────────────────────────────────────────────────────────┘  │
│                                    │                                         │
│                                    ▼                                         │
│   ╔══════════════════════════════════════════════════════════════════════╗  │
│   ║                      DOMAIN CORE (Pure Java)                          ║  │
│   ║   Aggregates │ Entities │ Value Objects │ Domain Events │ Services   ║  │
│   ║                                                                        ║  │
│   ║   ⚠️  NO FRAMEWORK DEPENDENCIES - PURE BUSINESS LOGIC ONLY            ║  │
│   ╚══════════════════════════════════════════════════════════════════════╝  │
│                                    │                                         │
│                                    ▼                                         │
│   ┌──────────────────────────────────────────────────────────────────────┐  │
│   │                       DRIVEN ADAPTERS (Output)                        │  │
│   │   PostgreSQL │ Redis │ Kafka Producer │ External APIs │ Email        │  │
│   └──────────────────────────────────────────────────────────────────────┘  │
│                                                                              │
└─────────────────────────────────────────────────────────────────────────────┘
```

### Why Hexagonal Architecture?

| Reason | Technical Benefit | Decisional Benefit |
|--------|-------------------|-------------------|
| **Core is Pure** | Domain logic has zero framework dependencies | Business rules don't change when you switch from SQL to NoSQL |
| **Testability** | Domain tested in milliseconds without containers | Faster development feedback loop |
| **Flexibility** | Adapters are "plugins" | Can swap PostgreSQL ↔ MongoDB without touching business logic |
| **Risk Mitigation** | Database is an implementation detail | The "SQL vs NoSQL" decision becomes slightly more reversible |

---

## 🛠️ Technology Stack

### Core Application

| Technology | Technical Reason | Decisional Reason |
|------------|------------------|-------------------|
| **Java 21** | Virtual Threads (Project Loom) for high-throughput I/O | Handles 100K+ concurrent connections with simple blocking code—no reactive complexity |
| **Spring Boot 3.2+** | Production-ready, massive ecosystem, native Virtual Threads support | Team familiarity, hiring pool, long-term support |
| **Gradle (Kotlin DSL)** | Incremental builds, type-safe configuration | Faster builds than Maven, better IDE support |

#### Why Java 21 Virtual Threads?

```
Traditional Threads:                  Virtual Threads:
┌─────────────────┐                   ┌─────────────────┐
│  1 Request =    │                   │  1 Request =    │
│  1 OS Thread    │                   │  1 Virtual Thread│
│  (~1MB stack)   │                   │  (~1KB stack)   │
└─────────────────┘                   └─────────────────┘
        │                                     │
        ▼                                     ▼
   200 threads =                         200,000 VTs =
   200MB RAM minimum                     200MB RAM

   ⚠️ Blocking = Thread blocked          ✅ Blocking = Thread yields
   ⚠️ Need reactive/async code           ✅ Simple imperative code
```

**Technical**: Virtual threads let you write simple blocking code that scales like reactive code.

**Decisional**: Your team doesn't need to learn reactive programming (RxJava/Reactor), reducing cognitive load and bugs.

---

### Database Layer

| Technology | Technical Reason | Decisional Reason |
|------------|------------------|-------------------|
| **PostgreSQL 16** | ACID, JSONB for events, enterprise-grade | Regulatory compliance requires strong consistency guarantees |
| **Event Store (PostgreSQL)** | Immutable append-only ledger, perfect audit trail | Financial regulations require complete transaction history |
| **Redis** | Sub-millisecond reads, atomic operations | Balance queries need <10ms response for real-time apps |

#### Why Event Sourcing for the Ledger?

```
Traditional CRUD:                     Event Sourcing:
┌─────────────────┐                   ┌─────────────────────────────────┐
│  balance: 1000  │                   │ AccountCreated    { bal: 0 }   │
│  (current state)│                   │ MoneyDeposited    { +500 }     │
└─────────────────┘                   │ MoneyDeposited    { +700 }     │
                                      │ MoneyWithdrawn    { -200 }     │
       ❌ Where did 1000              │ Current State     → 1000       │
          come from?                  └─────────────────────────────────┘
       ❌ Was there fraud?                     ✅ Complete audit trail
       ❌ What was balance                     ✅ Time-travel queries
          last Tuesday?                        ✅ Regulatory compliance
```

**Technical**: Every state change is recorded. Aggregates are reconstituted by replaying events.

**Decisional**: 
- Regulators can audit every transaction
- Dispute resolution: "What was the balance at 3:47 PM?"
- Fraud detection: Pattern analysis across event history

---

### Infrastructure

| Technology | Technical Reason | Decisional Reason |
|------------|------------------|-------------------|
| **K3s** | Lightweight Kubernetes (~512MB RAM) | Same K8s API as production, runs on $25/month VPS |
| **Linkerd** | Zero-config mTLS, TCP-level encryption | Compliance: All internal traffic encrypted without code changes |
| **nginx-ingress** | Battle-tested, predictable behavior | Better documentation than Traefik, easier Cloudflare integration |
| **ArgoCD** | GitOps: Git is the source of truth | Audit trail for all deployments, easy rollbacks |
| **Kafka** | High-throughput event streaming | Decouples services, enables async processing, replay capability |

#### Why Linkerd (Service Mesh)?

```
Without Service Mesh:                 With Linkerd:
┌─────────────────┐                   ┌─────────────────┐
│   Service A     │──── HTTP ────▶    │   Service A     │──── mTLS ────▶
└─────────────────┘  (plaintext)      └─────────────────┘  (encrypted)
                                              │
       ❌ Traffic visible                     │ Automatic:
       ❌ No retry logic                      │ ✅ Encryption
       ❌ No load balancing                   │ ✅ Retries
       ❌ No observability                    │ ✅ Circuit breaking
                                              │ ✅ Golden metrics
```

**Technical**: Linkerd automatically adds mTLS, retries, timeouts, and observability.

**Decisional**: 
- **Compliance**: "All internal traffic is encrypted" ✓ (without changing any code)
- **Reliability**: Automatic retries reduce transient failures
- **Visibility**: See latency percentiles per service without instrumentation

---

### Observability

| Technology | Technical Reason | Decisional Reason |
|------------|------------------|-------------------|
| **Grafana Alloy** | Single agent for metrics + logs + traces | Reduces operational complexity (1 agent vs 3) |
| **Prometheus** | Pull-based metrics, battle-tested | Industry standard, massive community |
| **Tempo** | Distributed tracing, Grafana native | See request flow across services |
| **Loki** | Log aggregation, label-based | Same query language as Prometheus |

#### Why Unified Observability?

```
Before (3 agents):                    After (Grafana Alloy):
┌──────────────────┐                  ┌──────────────────┐
│ Prometheus Agent │ ─── metrics      │                  │
├──────────────────┤                  │  Grafana Alloy   │─── OTLP ───▶
│ Promtail         │ ─── logs         │  (single agent)  │
├──────────────────┤                  │                  │
│ OTel Collector   │ ─── traces       └──────────────────┘
└──────────────────┘
   ~400MB RAM                            ~150MB RAM
```

**Technical**: OpenTelemetry Protocol (OTLP) provides unified telemetry pipeline.

**Decisional**: Fewer moving parts = fewer things to break at 3 AM.

---

## 📐 Design Patterns

### 1. Repository Pattern

> **"Don't let your business logic talk to the database directly. Use an Interface."**

```java
// Domain defines the PORT (interface)
public interface AccountRepository {
    Account load(AccountId id);
    void save(Account account);
}

// Infrastructure provides the ADAPTER (implementation)
@Repository
public class PostgresAccountRepository implements AccountRepository {
    // PostgreSQL-specific implementation
}

// Or...
@Repository  
public class MongoAccountRepository implements AccountRepository {
    // MongoDB implementation - same interface!
}
```

| Benefit | Explanation |
|---------|-------------|
| **Testability** | Unit tests mock the interface, run in milliseconds |
| **Flexibility** | Switch databases without changing domain code |
| **Reversibility** | The "SQL vs NoSQL" decision becomes less permanent |

---

### 2. Saga Pattern (Distributed Transactions)

For P2P transfers across accounts:

```
┌─────────────────────────────────────────────────────────────────┐
│                      TRANSFER SAGA                              │
├─────────────────────────────────────────────────────────────────┤
│                                                                 │
│  Step 1: Debit Source Account                                   │
│  ┌─────────┐     withdraw($100)     ┌─────────┐                │
│  │ Source  │ ──────────────────────▶│ Success │                │
│  └─────────┘                        └────┬────┘                │
│                                          │                      │
│  Step 2: Credit Target Account           ▼                      │
│  ┌─────────┐     deposit($100)      ┌─────────┐                │
│  │ Target  │ ──────────────────────▶│ Success │ ──▶ COMPLETE   │
│  └─────────┘                        └─────────┘                │
│        │                                                        │
│        │ If fails...                                           │
│        ▼                                                        │
│  ┌─────────────────────────────────┐                           │
│  │ COMPENSATE: Refund Source       │ ──▶ ROLLBACK              │
│  └─────────────────────────────────┘                           │
│                                                                 │
└─────────────────────────────────────────────────────────────────┘
```

**Technical**: Each step is a separate transaction. Compensation reverses failed operations.

**Decisional**: Works across microservices boundaries where distributed transactions (2PC) don't.

---

### 3. Outbox Pattern (Reliable Event Publishing)

```
┌─────────────────────────────────────────────────────────────────┐
│                   SINGLE DATABASE TRANSACTION                   │
│  ┌──────────────────┐    ┌──────────────────┐                  │
│  │ 1. Update State  │    │ 2. Write Event   │                  │
│  │   (accounts)     │    │   (outbox table) │                  │
│  └──────────────────┘    └──────────────────┘                  │
└─────────────────────────────────────────────────────────────────┘
                                    │
                                    ▼
            ┌────────────────────────────────────────┐
            │ 3. Publisher reads outbox, sends Kafka │
            │    Then marks event as published       │
            └────────────────────────────────────────┘
```

**Problem**: "What if we update the database but Kafka is down?"

**Solution**: Write event to outbox table in same transaction. Publisher polls and sends later.

**Guarantee**: Events are never lost, delivered at-least-once.

---

### 4. CQRS (Command Query Responsibility Segregation)

```
┌─────────────────┐                    ┌─────────────────┐
│    COMMANDS     │                    │     QUERIES     │
│  (Write Model)  │                    │  (Read Model)   │
└────────┬────────┘                    └────────┬────────┘
         │                                      │
         ▼                                      ▼
┌─────────────────┐                    ┌─────────────────┐
│   Event Store   │ ────events────▶    │   Projections   │
│  (PostgreSQL)   │                    │   (PostgreSQL)  │
│                 │                    │     + Redis     │
│  Append-only    │                    │  Denormalized   │
│  Optimized for  │                    │  Optimized for  │
│  consistency    │                    │  read speed     │
└─────────────────┘                    └─────────────────┘
```

**Technical**: Write model optimized for consistency. Read model optimized for queries.

**Decisional**: 
- Writes go to durable event store (PostgreSQL)
- Reads served from cache (Redis <10ms)
- Different scaling characteristics handled separately

---

## 🔒 Security Architecture

| Layer | Technology | What It Protects |
|-------|------------|------------------|
| **Edge** | Cloudflare | DDoS, WAF, SSL termination |
| **Ingress** | nginx + rate limiting | API abuse, request validation |
| **Service** | Linkerd mTLS | Service-to-service encryption |
| **Application** | Spring Security + Keycloak | Authentication, authorization |
| **Data** | PostgreSQL encryption | Data at rest |
| **Secrets** | Sealed Secrets | Secrets in Git (encrypted) |

### Authentication Flow

```
┌──────────┐    ┌───────────┐    ┌──────────────┐    ┌─────────────┐
│  Client  │───▶│ Keycloak  │───▶│ JWT Token    │───▶│ API Gateway │
└──────────┘    └───────────┘    │ (signed)     │    └──────┬──────┘
                                 └──────────────┘           │
                                                            ▼
                                                    ┌─────────────┐
                                                    │  Services   │
                                                    │ (validate   │
                                                    │  JWT sig)   │
                                                    └─────────────┘
```

### Step-Up Authentication

For sensitive operations (high-value transfers, add beneficiary):

```
Normal Auth Level ──▶ Request Transfer $10,000 ──▶ Step-Up Required!
                                                          │
                                                          ▼
                                                   ┌─────────────┐
                                                   │ OTP / FIDO2 │
                                                   │ Verification│
                                                   └──────┬──────┘
                                                          │
                                                          ▼
                                                   Elevated Auth ──▶ Transfer Approved
```

---

## 🌐 Infrastructure Decisions

### Why K3s over full Kubernetes?

| Aspect | K3s | Full K8s |
|--------|-----|----------|
| **RAM** | ~512MB | ~3-4GB |
| **Setup** | 1 command | Complex |
| **API Compatibility** | 100% | 100% |
| **Cost** | $25/month VPS | $100+/month |

**Decisional**: Same K8s skills, 1/4 the cost. Perfect for solo developer → small team scaling.

### Why Local-First Development?

```
Phase A: Local (Months 1-5)           Phase B: VPS (Months 6-7)
┌─────────────────────────┐           ┌─────────────────────────┐
│  k3d on your laptop     │           │   K3s on Hostinger      │
│  Cost: $0               │ ─────▶    │   Cost: ~$25/month      │
│  Same manifests!        │           │   Same manifests!       │
└─────────────────────────┘           └─────────────────────────┘
```

**Savings**: ~$125-175 in VPS costs during development.

---

## 📊 Project Structure

```
prometheus/
├── services/
│   └── account-service/
│       └── src/main/java/com/prometheus/account/
│           ├── api/              ← Driving Adapters (REST controllers)
│           ├── application/      ← Use Cases, Command/Query handlers
│           ├── domain/           ← Pure business logic (NO dependencies)
│           │   ├── model/        ← Aggregates, Entities, Value Objects
│           │   ├── event/        ← Domain Events
│           │   └── service/      ← Domain Services
│           └── infrastructure/   ← Driven Adapters (DB, Redis, Kafka)
│
├── k8s/
│   ├── base/                     ← Shared Kubernetes manifests
│   └── overlays/
│       ├── local/                ← Local overrides (reduced resources)
│       └── prod/                 ← Production overrides (secrets, scaling)
│
└── infrastructure/
    ├── local/                    ← k3d cluster config
    ├── linkerd/                  ← Service mesh
    ├── nginx-ingress/            ← Ingress controller
    └── grafana-alloy/            ← Observability
```

---

## 🧑‍💻 Local development

The fastest path is the [Quickstart](#-quickstart) at the top of this README.

### Prerequisites (typical)

- Docker Desktop (8GB+ RAM recommended)
- `kubectl`
- `helm`
- `tilt`
- Node.js (for `dashboard/`)
- Either:
  - **WSL2 + K3s** (recommended on Windows), or
  - **k3d** (local Docker-based Kubernetes)

### Common endpoints

- Tilt UI: `http://localhost:10350`

---

## 📚 Further Reading

- [Phase 1 Implementation Plan](./implementation_plan.md) - Detailed Phase 1 roadmap
- [Phase 2 Implementation Plan](./implementation_plan_phase2.md) - Core Banking & Payments
- [Architecture Decisions](./docs/decisions/) - ADRs for key decisions

---

## ⚖️ Summary: Why Every Choice Matters

| Choice | The "What" | The "Why" (Technical) | The "Why" (Decisional) |
|--------|------------|----------------------|------------------------|
| **Hexagonal Architecture** | Ports & Adapters | Isolate domain from infrastructure | DB decisions become reversible |
| **Event Sourcing** | Append-only events | Complete audit trail | Regulatory compliance, fraud detection |
| **Repository Pattern** | Interface abstraction | Testability | SQL↔NoSQL becomes easier |
| **Virtual Threads** | Java 21 Loom | High concurrency, simple code | No reactive learning curve |
| **K3s + Linkerd** | Lightweight mesh | Auto-mTLS, observability | Compliance without code changes |
| **Modular Monolith First** | Start simple | Lower complexity | Extract services when org needs it |

---

> *"The best architecture is the one that defers decisions until they absolutely must be made—and makes those decisions reversible when possible."*

---

## 📄 License

Licensed under the **Apache License 2.0**. See [`LICENSE`](./LICENSE).

