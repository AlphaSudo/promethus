# 🚀 Prometheus Banking Platform — V1 Roadmap

## Current Status Overview

| Area | Status | Completion |
|------|--------|------------|
| **Infrastructure (K8s)** | ✅ Done | 90% |
| **Backend (Account Service)** | ✅ Done | 85% |
| **Dashboard (Frontend)** | 🔧 In Progress | 75% |
| **Identity (Casdoor)** | ✅ Done | 80% |
| **Observability** | ❌ Not Started | 0% |
| **CI/CD** | ❌ Not Started | 0% |
| **Documentation** | 🔧 Partial | 40% |

---

## ✅ COMPLETED — What's Already Built

### 1. Infrastructure (K8s + Tilt)
- [x] K3s cluster running in WSL2
- [x] Tiltfile for hot-reload development workflow
- [x] PostgreSQL StatefulSet with secrets
- [x] Redis StatefulSet
- [x] Casdoor deployment (replaced Keycloak)
- [x] Kustomize overlays (base + local)
- [x] Port forwarding via Tilt (Postgres:15432, Redis:6379, Casdoor:8000)

### 2. Backend — Account Service (Spring Boot + Java 21)
- [x] Event Sourcing architecture (JDBC Event Store)
- [x] Domain model: `Account`, `AccountId`, `Currency`
- [x] Domain events: `AccountCreated`, `MoneyDeposited`, `MoneyWithdrawn`, `AccountClosed`
- [x] Application service: create account, deposit, withdraw, transfer, balance queries
- [x] Time-travel balance queries
- [x] Paginated transaction history
- [x] **NEW** Find account by owner ID (GET `/accounts/owner/{ownerId}`)
- [x] JWT authentication via Casdoor (OAuth2 Resource Server)
- [x] Role extraction from JWT claims (ROLE_USER, ROLE_STAFF, ROLE_ADMIN)
- [x] CORS configuration
- [x] Flyway DB migrations
- [x] Redis balance caching
- [x] OpenAPI/Swagger docs
- [x] Jib container image build
- [x] Kubernetes deployment + service manifests

### 3. Dashboard (React + Vite + Tailwind)
- [x] OIDC authentication flow (react-oidc-context)
- [x] **NEW** Landing page with animated hero, feature cards
- [x] **NEW** i18n support (English + Arabic with full RTL)
- [x] **NEW** Theme switching (dark/light mode with CSS custom properties)
- [x] **NEW** Auto account resolution from JWT (no manual ID entry)
- [x] **NEW** Role-based navigation (Admin link shown only for admins)
- [x] Dashboard home with balance card, recent transactions, quick actions
- [x] Transaction history page with pagination
- [x] Transfer page with validation
- [x] Settings page with profile info
- [x] **NEW** Admin page (system health overview)
- [x] Deposit/withdraw modals
- [x] Protected routes (redirect to landing if unauthenticated)
- [x] Framer Motion animations
- [x] Glassmorphism + neon cyber design system

### 4. Identity (Casdoor)
- [x] Casdoor deployed in K8s
- [x] Application/organization configured
- [x] JWT issuer + JWK Set URI configured in account-service
- [x] OIDC client configured in dashboard (.env)
- [x] Fresh database reset (admin/123 default credentials)

---

## 🔧 IN PROGRESS — Current Session Work

| Task | Status |
|------|--------|
| Casdoor DB reset (fresh admin access) | ✅ Done |
| Landing page (EN/AR, theme) | ✅ Done |
| Auto account resolution (JWT sub → account) | ✅ Done |
| AccountId.from() compilation fix | ✅ Done |
| Tilt rebuilding account-service with new endpoint | ⏳ Building |

---

## ❌ REMAINING — What's Needed for V1 Release

### Phase 1: Core Functionality (Priority: HIGH)

#### 1.1 Casdoor Configuration (1-2 hours)
- [ ] Log into Casdoor admin at http://localhost:8000 (admin/123)
- [ ] Create your application (confirm client ID matches `VITE_AUTH_CLIENT_ID`)
- [ ] Set redirect URIs: `http://localhost:5173/` (OIDC callback)
- [ ] Create roles: `user`, `staff`, `admin`
- [ ] Assign roles to test users
- [ ] Test login flow end-to-end: Landing → Casdoor → Dashboard

#### 1.2 Account Service — Missing Features (3-4 hours)
- [ ] **Account closure endpoint** — close account, prevent further transactions
- [ ] **Input validation hardening** — amount > 0, currency matching on deposit/withdraw
- [ ] **Idempotency keys** — prevent duplicate transactions on retry
- [ ] **Error handling** — custom exception handler returning structured error responses
- [ ] **Account type support** — CHECKING vs SAVINGS business rules

#### 1.3 Dashboard — Polish (2-3 hours)
- [ ] **Toast notifications** — success/error feedback for all operations (Sonner already installed)
- [ ] **Form validation** — proper error messages for all inputs
- [ ] **Loading skeletons** — better loading states instead of spinners
- [ ] **Responsive mobile UI** — test and fix mobile layout issues
- [ ] **Logout flow** — clear all cached data and tokens on sign out
- [ ] **404 page** — proper not-found page

---

### Phase 2: Security & Resilience (Priority: HIGH) ✅ COMPLETED

#### 2.1 Security Hardening (2-3 hours) ✅
- [x] **CSRF protection** — evaluated: correctly disabled for SPA + JWT stateless setup
- [x] **Rate limiting** — Bucket4j per-user token-bucket via @RateLimit annotation
- [x] **Request size limits** — Tomcat max 2MB, prevents large payload attacks
- [x] **Security headers** — CSP, X-Frame-Options DENY, Referrer-Policy, Permissions-Policy
- [x] **Audit logging** — AuditLogFilter with user ID, IP, timestamp, MDC context
- [x] **JWT token refresh** — OIDC silent renewal + 401 auto-retry in frontend

#### 2.2 Data Integrity (1-2 hours) ✅
- [x] **Optimistic concurrency** — verified DuplicateKeyException in event store
- [x] **Balance validation** — verified negative balance prevention in domain model
- [x] **Currency mismatch prevention** — explicit cross-account check in transfers
- [x] **Event store snapshots** — auto-snapshot every 50 events, snapshot-accelerated loading

---

### Phase 3: Observability (Priority: MEDIUM)

#### 3.1 Logging & Monitoring (3-4 hours)
- [ ] **Structured logging** — JSON log format for all services
- [ ] **Spring Boot Actuator** — health, metrics, info endpoints (partially done)
- [ ] **Grafana + Prometheus** — basic dashboards for service health
- [ ] **Grafana Alloy** — unified observability agent (per implementation plan)
- [ ] **Loki** — log aggregation
- [ ] **Tempo** — distributed tracing (OpenTelemetry)

#### 3.2 Alerting (1-2 hours)
- [ ] **Health check alerts** — service down, high error rate
- [ ] **Business alerts** — large transactions, failed login attempts

---

### Phase 4: Testing (Priority: MEDIUM)

#### 4.1 Backend Tests (4-6 hours)
- [ ] **Unit tests** — Account domain model (deposit, withdraw, transfer logic)
- [ ] **Integration tests** — Repository layer with Testcontainers (PostgreSQL)
- [ ] **Controller tests** — API endpoint tests with MockMvc
- [ ] **Security tests** — authentication/authorization scenarios
- [ ] **Event sourcing tests** — event replay, snapshot restore

#### 4.2 Frontend Tests (2-3 hours)
- [ ] **Component tests** — Vitest + React Testing Library
- [ ] **Hook tests** — useUserAccount, useBanking hooks
- [ ] **E2E smoke test** — Playwright: landing → login → dashboard → deposit

---

### Phase 5: DevOps & CI/CD (Priority: MEDIUM)

#### 5.1 GitHub Actions (2-3 hours)
- [ ] **CI pipeline** — build, test, lint on every PR
- [ ] **Security scanning** — Trivy for container images
- [ ] **Artifact publishing** — push images to GHCR (GitHub Container Registry)

#### 5.2 Production Prep (3-4 hours)
- [ ] **Production overlay** — k8s/overlays/prod/ with real secrets (Sealed Secrets)
- [ ] **Ingress configuration** — nginx-ingress for production routing
- [ ] **TLS certificates** — cert-manager + Let's Encrypt
- [ ] **Database backups** — Velero or pg_dump CronJob
- [ ] **Resource limits tuning** — proper CPU/memory limits for production

---

### Phase 6: Documentation (Priority: LOW for V1)

- [ ] **API documentation** — OpenAPI/Swagger is auto-generated, but needs review
- [ ] **README update** — quick start guide, architecture diagram
- [ ] **Local setup guide** — step-by-step for new developers
- [ ] **ADRs** — Architecture Decision Records for key choices

---

## 📊 Estimated Effort for V1

| Phase | Effort | Priority | V1 Required? |
|-------|--------|----------|--------------|
| Phase 1: Core Functionality | 6-9 hours | 🔴 HIGH | ✅ Yes |
| Phase 2: Security & Resilience | 3-5 hours | 🔴 HIGH | ✅ Yes |
| Phase 3: Observability | 4-6 hours | 🟡 MEDIUM | ❌ V1.1 |
| Phase 4: Testing | 6-9 hours | 🟡 MEDIUM | ⚠️ Partial |
| Phase 5: DevOps & CI/CD | 5-7 hours | 🟡 MEDIUM | ❌ V1.1 |
| Phase 6: Documentation | 2-3 hours | 🟢 LOW | ⚠️ Partial |
| **TOTAL for V1 MVP** | **~15-23 hours** | | |
| **TOTAL for V1 Complete** | **~26-39 hours** | | |

---

## 🎯 V1 MVP Definition (Minimum Viable Product)

A **V1 MVP** means a working banking demo that you can show:

1. ✅ User opens app → sees beautiful landing page
2. ✅ User selects language (EN/AR) and theme (dark/light)
3. ✅ User clicks "Sign In" → redirects to Casdoor login
4. ✅ After login → auto-resolves their banking account
5. ✅ User sees dashboard with balance, transactions, actions
6. ✅ User can deposit, withdraw, transfer money
7. ✅ Admin sees admin panel with system health
8. ⏳ All operations have proper error handling and feedback
9. ⏳ Casdoor has proper users/roles configured
10. ⏳ Security basics are in place (rate limiting, validation)

**Items 1-7 are done. Items 8-10 are the remaining V1 work.**

---

## 🗓️ Suggested Next Steps (in order)

1. **Verify the account-service build** — Tilt should rebuild after the compilation fix
2. **Configure Casdoor** — create application, set redirect URIs, create test users
3. **Test end-to-end flow** — Landing → Login → Dashboard → Deposit → Verify
4. **Add toast notifications** — success/error feedback for all operations
5. **Security hardening** — rate limiting, input validation, audit logging
6. **Write basic tests** — at least domain model unit tests
7. **Polish mobile UI** — responsive testing
8. **Tag V1 release** — `git tag v1.0.0`
