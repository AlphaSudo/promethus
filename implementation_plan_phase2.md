# 🔥 Project Prometheus - Phase 2: Core Banking & Payments Implementation Plan
### Months 8-15 (Following Phase 1 Foundation)
### Solo Developer | Building on K3s + Linkerd Infrastructure

---

## 📋 Executive Summary

Phase 2 takes the **foundation built in Phase 1** and implements the **core banking functionality** outlined in the Prometheus 15-month roadmap. This phase focuses on:

- **Event Sourcing** for the Ledger module
- **Internal P2P Transfers**
- **Kafka Integration** for event publishing
- **Payment Integrations** (SEPA sandbox)
- **Advanced Authentication** (Step-up auth, FIDO2)
- **Production Readiness** (Fraud scoring, Load testing)

> [!IMPORTANT]  
> **Prerequisites**: Phase 1 must be completed. Your infrastructure should be:
> - K3s cluster running on VPS (Hostinger KVM4)
> - Account-service deployed with basic REST API
> - Keycloak, PostgreSQL, Redis operational
> - ArgoCD GitOps pipeline working

---

## 🎯 Phase 2 Overview

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                    PHASE 2: CORE BANKING & PAYMENTS                          │
│                         (Months 8-15 of Prometheus)                          │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                              │
│  PART A: CORE BANKING (Months 8-11)                                         │
│  ═══════════════════════════════════                                         │
│                                                                              │
│  • Complete Event Sourcing implementation                                    │
│  • Internal transfers (P2P)                                                  │
│  • Kafka event publishing                                                    │
│  • Projection builders (transaction history)                                │
│  • Redis balance caching                                                     │
│  • React dashboard (basic)                                                   │
│                                                                              │
│ ─────────────────────────────────────────────────────────────────────────── │
│                                                                              │
│  PART B: PAYMENTS & AUTH (Months 12-13)                                     │
│  ═══════════════════════════════════════                                     │
│                                                                              │
│  • Step-up authentication                                                    │
│  • FIDO2/WebAuthn support                                                   │
│  • Device fingerprinting                                                     │
│  • SEPA integration (sandbox)                                               │
│  • Beneficiary management                                                    │
│  • Virtual card issuance (sandbox)                                          │
│                                                                              │
│ ─────────────────────────────────────────────────────────────────────────── │
│                                                                              │
│  PART C: PRODUCTION READY (Months 14-15)                                    │
│  ════════════════════════════════════════                                    │
│                                                                              │
│  • Fraud scoring (rules-based + ML model)                                   │
│  • AML screening integration                                                 │
│  • Load testing (target: 1000 TPS)                                          │
│  • Chaos engineering                                                         │
│  • PCI-DSS gap assessment                                                   │
│  • Beta launch (100 users)                                                   │
│                                                                              │
└─────────────────────────────────────────────────────────────────────────────┘
```

---

## 📊 Phase 2 Architecture Evolution

### From Phase 1 (Modular Monolith) → Phase 2 (Strategic Extraction)

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                    PHASE 2 ARCHITECTURE EVOLUTION                            │
│                    (Strategic Microservices Extraction)                      │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                              │
│  WHY EXTRACT:                                                                │
│  ─────────────                                                               │
│  • Ledger extracted: Different scaling needs (read-heavy vs write-heavy)    │
│  • Payments extracted: Team autonomy for rapid iteration                     │
│  • Cards NOT extracted: Still coupled, small team                            │
│                                                                              │
│  ┌─────────────────────────────────────────────────────────────────────┐    │
│  │                           API GATEWAY                                │    │
│  └──────────────────────────────┬──────────────────────────────────────┘    │
│                                 │                                            │
│         ┌───────────────────────┼───────────────────────┐                   │
│         │                       │                       │                    │
│         ▼                       ▼                       ▼                    │
│  ┌─────────────┐        ┌─────────────┐        ┌─────────────────────┐      │
│  │   LEDGER    │        │  PAYMENTS   │        │    CORE SERVICE     │      │
│  │   SERVICE   │◄──────►│   SERVICE   │◄──────►│  (Identity + Cards) │      │
│  │             │  gRPC  │             │  gRPC  │                     │      │
│  │ Event Store │        │ SEPA/SWIFT  │        │ Still a monolith    │      │
│  │ Projections │        │ FX Engine   │        │ (and that's OK)     │      │
│  └──────┬──────┘        └──────┬──────┘        └──────────┬──────────┘      │
│         │                      │                          │                  │
│         └──────────────────────┼──────────────────────────┘                  │
│                                │                                             │
│                                ▼                                             │
│  ┌─────────────────────────────────────────────────────────────────────┐    │
│  │                       KAFKA (Event Backbone)                         │    │
│  │  Topics: ledger.events | payments.events | fraud.scores | ...        │    │
│  └─────────────────────────────────────────────────────────────────────┘    │
│                                                                              │
└─────────────────────────────────────────────────────────────────────────────┘
```

---

## 📅 Phase 2 Detailed Timeline

### Month 8-9: Event Sourcing & Kafka Integration 📦

#### Week 1-2: Complete Event Store Implementation

```
Day 1-3: PostgreSQL Event Store Tables
───────────────────────────────────────────────
□ Create ledger_events table (if not exists):
```

```sql
-- Database migration: V2__ledger_events.sql
CREATE TABLE IF NOT EXISTS ledger_events (
    event_id            UUID PRIMARY KEY,
    account_id          UUID NOT NULL,
    sequence_number     BIGINT NOT NULL,
    event_type          VARCHAR(100) NOT NULL,
    event_version       INTEGER NOT NULL DEFAULT 1,
    event_data          JSONB NOT NULL,
    metadata            JSONB,
    occurred_at         TIMESTAMPTZ NOT NULL,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    
    CONSTRAINT uq_account_sequence UNIQUE (account_id, sequence_number)
);

CREATE INDEX idx_events_account_seq ON ledger_events (account_id, sequence_number);
CREATE INDEX idx_events_occurred_at ON ledger_events (account_id, occurred_at);

-- Immutability trigger
CREATE OR REPLACE FUNCTION prevent_event_modification()
RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION 'Events are immutable and cannot be modified or deleted';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_prevent_update
    BEFORE UPDATE ON ledger_events
    FOR EACH ROW EXECUTE FUNCTION prevent_event_modification();

CREATE TRIGGER trg_prevent_delete
    BEFORE DELETE ON ledger_events
    FOR EACH ROW EXECUTE FUNCTION prevent_event_modification();
```

```
Day 4-5: Implement EventStoreRepository
───────────────────────────────────────────────
□ Create PostgresEventStoreRepository.java:
  - append() with optimistic concurrency
  - loadAll() for account reconstitution
  - loadFromSequence() for snapshot-based loading
  - loadBetween() for time-travel queries

□ Create domain events with versioning:
  - AccountCreatedEvent
  - MoneyDepositedEvent
  - MoneyWithdrawnEvent
  - TransferExecutedEvent

□ Integration tests with Testcontainers

Day 6-7: Snapshot Mechanism
───────────────────────────────────────────────
□ Create account_snapshots table
□ Implement SnapshotRepository
□ Configure threshold-based snapshots (every 100 events)
□ Implement Account.reconstituteFromSnapshot()
□ Performance tests: reconstitution time
```

#### Week 3-4: Kafka Setup & Event Publishing

```
Day 1-3: Install Kafka on K3s
───────────────────────────────────────────────
□ Add Strimzi Kafka Operator:
  kubectl create namespace kafka
  kubectl apply -f 'https://strimzi.io/install/latest?namespace=kafka' -n kafka

□ Create Kafka cluster (lightweight for single node):
```

```yaml
# k8s/base/kafka/kafka-cluster.yaml
apiVersion: kafka.strimzi.io/v1beta2
kind: Kafka
metadata:
  name: prometheus-kafka
  namespace: kafka
spec:
  kafka:
    version: 3.6.1
    replicas: 1
    listeners:
      - name: plain
        port: 9092
        type: internal
        tls: false
    config:
      offsets.topic.replication.factor: 1
      transaction.state.log.replication.factor: 1
      transaction.state.log.min.isr: 1
    storage:
      type: jbod
      volumes:
      - id: 0
        type: persistent-claim
        size: 10Gi
        deleteClaim: false
    resources:
      requests:
        memory: 512Mi
        cpu: 250m
      limits:
        memory: 1Gi
        cpu: 500m
  zookeeper:
    replicas: 1
    storage:
      type: persistent-claim
      size: 5Gi
      deleteClaim: false
    resources:
      requests:
        memory: 256Mi
        cpu: 100m
      limits:
        memory: 512Mi
        cpu: 250m
  entityOperator:
    topicOperator: {}
    userOperator: {}
```

```
□ Create Kafka topics:
```

```yaml
# k8s/base/kafka/topics.yaml
apiVersion: kafka.strimzi.io/v1beta2
kind: KafkaTopic
metadata:
  name: ledger.events
  namespace: kafka
  labels:
    strimzi.io/cluster: prometheus-kafka
spec:
  partitions: 3
  replicas: 1
  config:
    retention.ms: 604800000  # 7 days
    cleanup.policy: delete
---
apiVersion: kafka.strimzi.io/v1beta2
kind: KafkaTopic
metadata:
  name: payments.events
  namespace: kafka
  labels:
    strimzi.io/cluster: prometheus-kafka
spec:
  partitions: 3
  replicas: 1
```

```
Day 4-5: Outbox Pattern Implementation
───────────────────────────────────────────────
□ Create outbox_events table
□ Implement OutboxPublisher service
□ Option A: Transactional Outbox with polling
□ Option B: Debezium CDC (recommended for production)

□ Add Spring Kafka dependencies to build.gradle.kts:
```

```kotlin
dependencies {
    // Kafka
    implementation("org.springframework.kafka:spring-kafka")
    
    // For Outbox pattern
    implementation("io.debezium:debezium-embedded:2.5.0.Final")
    implementation("io.debezium:debezium-connector-postgres:2.5.0.Final")
}
```

```
Day 6-7: Event Publishing Integration
───────────────────────────────────────────────
□ Modify HybridAccountRepository to publish events
□ Create Kafka producer configuration
□ Test event flow: Command → Event Store → Kafka
□ Monitor Kafka with kafka-ui or Kafdrop
```

---

### Month 10: Internal Transfers & Projections 💸

#### Week 1-2: P2P Transfer Implementation

```
Day 1-3: Transfer Domain Logic
───────────────────────────────────────────────
□ Implement TransferService:
  - initiateTransfer(fromAccount, toAccount, amount)
  - Atomic debit + credit using Saga pattern
  - Rollback on failure

□ Create TransferSaga:
```

```java
// services/account-service/src/main/java/com/prometheus/account/application/TransferSaga.java
@Service
public class TransferSaga {
    
    private final AccountRepository accountRepository;
    private final EventPublisher eventPublisher;
    
    public TransferResult execute(TransferCommand command) {
        // Step 1: Debit source account
        Account source = accountRepository.load(command.sourceAccountId());
        TransactionId txId = source.withdraw(
            command.amount(),
            command.reference(),
            WithdrawalDestination.INTERNAL_DEBIT
        );
        accountRepository.save(source);
        
        try {
            // Step 2: Credit target account
            Account target = accountRepository.load(command.targetAccountId());
            target.deposit(
                command.amount(),
                command.reference(),
                DepositSource.INTERNAL_CREDIT,
                txId
            );
            accountRepository.save(target);
            
            // Step 3: Publish transfer completed event
            eventPublisher.publish(new TransferCompletedEvent(txId));
            
            return TransferResult.success(txId);
            
        } catch (Exception e) {
            // Compensate: Refund source account
            source.deposit(
                command.amount(),
                "REFUND: " + command.reference(),
                DepositSource.INTERNAL_CREDIT
            );
            accountRepository.save(source);
            
            return TransferResult.failed(e.getMessage());
        }
    }
}
```

```
Day 4-5: Transfer REST API
───────────────────────────────────────────────
□ Create TransferController:
  POST /api/v1/transfers
  GET  /api/v1/transfers/{id}
  GET  /api/v1/transfers?accountId={id}

□ Request/Response DTOs with validation
□ Idempotency handling for transfers
□ Integration tests

Day 6-7: Multi-Currency Support (Prep)
───────────────────────────────────────────────
□ Add FX rate service interface
□ Mock FX provider for testing
□ Cross-currency transfer validation
□ Document FX integration points for Phase 3
```

#### Week 3-4: Projection Builders

```
Day 1-3: Transaction History Projection
───────────────────────────────────────────────
□ Create transaction_history table
□ Implement TransactionHistoryProjector (Kafka consumer):
```

```java
// Kafka consumer that builds read model
@Component
public class TransactionHistoryProjector {
    
    @KafkaListener(topics = "ledger.events", groupId = "transaction-history")
    public void handle(LedgerEvent event) {
        switch (event) {
            case MoneyDepositedEvent deposit -> {
                jdbcTemplate.update("""
                    INSERT INTO transaction_history 
                    (account_id, transaction_id, direction, amount, currency, 
                     balance_after, reference, occurred_at)
                    VALUES (?, ?, 'CREDIT', ?, ?, ?, ?, ?)
                """, deposit.accountId(), deposit.transactionId(), 
                   deposit.amount().amount(), deposit.amount().currency().code(),
                   calculateBalanceAfter(deposit), deposit.reference(), 
                   deposit.occurredAt());
            }
            case MoneyWithdrawnEvent withdrawal -> {
                // Similar insert with 'DEBIT' direction
            }
            // ... other event types
        }
    }
}
```

```
□ Transaction history API:
  GET /api/v1/accounts/{id}/transactions
  Query params: fromDate, toDate, direction, page, size

□ Pagination implementation
□ Search by reference (PostgreSQL trigram index)

Day 4-7: Redis Balance Cache
───────────────────────────────────────────────
□ Implement BalanceCacheRepository with Redis

□ Add Spring Data Redis configuration:
```

```yaml
spring:
  data:
    redis:
      host: redis.prometheus.svc.cluster.local
      port: 6379
      timeout: 2000ms
      lettuce:
        pool:
          max-active: 8
          max-idle: 4
          min-idle: 1
```

```
□ Cache warming on application startup
□ Cache invalidation on balance updates
□ Fallback to PostgreSQL on cache miss
□ Performance comparison: cached vs uncached
```

---

### Month 11: Dashboard & Load Testing 📊

#### Week 1-2: Basic React Dashboard

```
Day 1-4: React SPA Setup
───────────────────────────────────────────────
□ Initialize React project:
  npx -y create-vite@latest dashboard -- --template react-ts
  cd dashboard
  npm install

□ Install dependencies:
  npm install @tanstack/react-query axios react-router-dom
  npm install @headlessui/react @heroicons/react
  npm install -D tailwindcss postcss autoprefixer

□ Create components:
  - AccountList
  - AccountDetails
  - TransactionHistory
  - TransferForm
  - BalanceCard

Day 5-7: Dashboard Features
───────────────────────────────────────────────
□ Account overview page
□ Transaction history with pagination
□ Transfer form with validation
□ Real-time balance updates (polling or WebSocket)
□ Keycloak integration for authentication
```

#### Week 3-4: Load Testing & Optimization

```
Day 1-3: k6 Load Testing
───────────────────────────────────────────────
□ Install k6:
  # Windows
  choco install k6
  
  # Mac
  brew install k6

□ Create load test script:
```

```javascript
// load-tests/banking-load-test.js
import http from 'k6/http';
import { check, sleep } from 'k6';
import { Rate } from 'k6/metrics';

const errorRate = new Rate('errors');

export const options = {
  stages: [
    { duration: '2m', target: 50 },   // Ramp up
    { duration: '5m', target: 100 },  // Sustained load
    { duration: '2m', target: 200 },  // Peak load
    { duration: '2m', target: 0 },    // Ramp down
  ],
  thresholds: {
    http_req_duration: ['p(95)<200', 'p(99)<500'],
    errors: ['rate<0.01'],
  },
};

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';

export default function () {
  // Get balance
  let res = http.get(`${BASE_URL}/api/v1/accounts/${__VU}/balance`);
  check(res, { 'balance status 200': (r) => r.status === 200 });
  errorRate.add(res.status !== 200);

  sleep(1);

  // Get transactions
  res = http.get(`${BASE_URL}/api/v1/accounts/${__VU}/transactions?page=0&size=10`);
  check(res, { 'transactions status 200': (r) => r.status === 200 });
  
  sleep(1);
}
```

```
□ Run load tests:
  k6 run --vus 100 --duration 5m load-tests/banking-load-test.js

□ Target metrics:
  - 500 TPS sustained for 30 minutes
  - P95 latency < 200ms
  - P99 latency < 500ms
  - Error rate < 0.1%

Day 4-7: Performance Optimization
───────────────────────────────────────────────
□ Enable Virtual Thread monitoring
□ JVM tuning (ZGC configuration)
□ Connection pool optimization
□ Query analysis with EXPLAIN ANALYZE
□ Add missing database indexes
□ Configure HikariCP pool sizing
```

---

### Month 12-13: Payments & Advanced Auth 🔐

#### Week 1-2: Step-up Authentication

```
Day 1-3: Keycloak Configuration
───────────────────────────────────────────────
□ Configure step-up authentication in Keycloak:
  - Create "high-security" authentication flow
  - Add OTP requirement for sensitive operations
  - Configure authentication level claim

□ Create StepUpAuthService:
```

```java
@Service
public class StepUpAuthService {
    
    private final KeycloakClient keycloak;
    
    public boolean requiresStepUp(String operation, Authentication auth) {
        if (isSensitiveOperation(operation)) {
            String authLevel = extractAuthLevel(auth);
            return !"mfa".equals(authLevel);
        }
        return false;
    }
    
    public StepUpChallenge initiateStepUp(String userId) {
        // Generate challenge for OTP or biometric
        return keycloak.createAuthenticationSession(userId, "mfa");
    }
    
    private boolean isSensitiveOperation(String operation) {
        return Set.of(
            "TRANSFER_HIGH_VALUE",
            "ADD_BENEFICIARY", 
            "CHANGE_PASSWORD"
        ).contains(operation);
    }
}
```

```
Day 4-7: FIDO2/WebAuthn Support
───────────────────────────────────────────────
□ Add WebAuthn dependencies:
  implementation("com.webauthn4j:webauthn4j-core:0.22.0.RELEASE")

□ Create WebAuthnService:
  - registerCredential()
  - verifyAssertion()
  - Device management endpoints

□ Frontend integration for biometric registration
```

#### Week 3-4: SEPA Integration (Sandbox)

```
Day 1-4: SEPA Payment Service
───────────────────────────────────────────────
□ Create PaymentService interface:
```

```java
public interface PaymentService {
    PaymentResult initiateSepaTransfer(SepaPaymentRequest request);
    PaymentStatus getPaymentStatus(String paymentId);
    void handlePaymentWebhook(PaymentWebhook webhook);
}
```

```
□ Implement mock SEPA provider for testing
□ Create sandbox integration (e.g., with Modulr, Railsr, or Swan)
□ IBAN validation
□ Beneficiary management

Day 5-7: Beneficiary Management
───────────────────────────────────────────────
□ Create Beneficiary entity and repository
□ REST API:
  POST   /api/v1/beneficiaries
  GET    /api/v1/beneficiaries
  DELETE /api/v1/beneficiaries/{id}
□ Beneficiary verification flow
□ Trusted beneficiary concept (skip step-up after X days)
```

---

### Month 14-15: Production Ready 🚀

#### Week 1-2: Fraud Scoring

```
Day 1-4: Rules-Based Fraud Detection
───────────────────────────────────────────────
□ Create FraudRuleEngine:
```

```java
@Component
public class FraudRuleEngine {
    
    private final List<FraudRule> rules = List.of(
        new HighValueTransactionRule(10000L),
        new RapidSuccessionRule(Duration.ofMinutes(5), 5),
        new NewBeneficiaryRule(Duration.ofDays(7)),
        new UnusualTimeRule(LocalTime.of(2, 0), LocalTime.of(5, 0)),
        new VelocityLimitRule(50000L, Duration.ofDays(1))
    );
    
    public FraudScore evaluate(Transaction transaction, AccountContext context) {
        int score = 0;
        List<String> triggeredRules = new ArrayList<>();
        
        for (FraudRule rule : rules) {
            RuleResult result = rule.evaluate(transaction, context);
            if (result.triggered()) {
                score += result.weight();
                triggeredRules.add(rule.name());
            }
        }
        
        return new FraudScore(score, determineAction(score), triggeredRules);
    }
    
    private FraudAction determineAction(int score) {
        if (score >= 80) return FraudAction.BLOCK;
        if (score >= 50) return FraudAction.STEP_UP;
        if (score >= 30) return FraudAction.FLAG_FOR_REVIEW;
        return FraudAction.ALLOW;
    }
}
```

```
Day 5-7: ML Model Integration (Optional)
───────────────────────────────────────────────
□ Prepare training data export
□ Create simple anomaly detection model (Python/scikit-learn)
□ Export model or create REST endpoint
□ Integrate with FraudScoreService
□ A/B testing framework for rules vs ML
```

#### Week 3-4: Production Hardening

```
Day 1-3: Chaos Engineering
───────────────────────────────────────────────
□ Install Chaos Mesh:
  kubectl apply -f https://raw.githubusercontent.com/chaos-mesh/chaos-mesh/main/install.yaml

□ Create chaos experiments:
  - Pod failure
  - Network latency injection
  - PostgreSQL connection failure
  - Redis unavailability

□ Verify graceful degradation
□ Update runbook with failure scenarios

Day 4-5: Security Audit
───────────────────────────────────────────────
□ OWASP Top 10 review
□ API security testing (OWASP ZAP)
□ Secrets rotation test
□ Penetration testing (basic)
□ PCI-DSS gap assessment document

Day 6-7: Beta Launch Prep
───────────────────────────────────────────────
□ Load test at 1000 TPS for 1 hour
□ Disaster recovery drill
□ Complete documentation:
  - Architecture diagrams
  - API documentation (OpenAPI)
  - Runbook
  - Incident response plan

□ Beta user onboarding flow
□ Monitoring dashboards final review
□ Alert thresholds tuning
```

---

## 🎯 Phase 2 Exit Criteria

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                    PHASE 2 EXIT CRITERIA                                     │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                              │
│  ✅ CORE BANKING (Verified in Months 8-11)                                   │
│  □ Event sourcing with PostgreSQL event store                               │
│  □ Snapshot mechanism working (every 100 events)                            │
│  □ Kafka integration for event publishing                                    │
│  □ Internal P2P transfers working                                            │
│  □ Transaction history projection (read model)                              │
│  □ Redis balance cache with <10ms reads                                      │
│  □ React dashboard deployed                                                  │
│  □ 500 TPS sustained for 30 minutes                                         │
│                                                                              │
│  ✅ PAYMENTS & AUTH (Verified in Months 12-13)                               │
│  □ Step-up authentication for sensitive operations                          │
│  □ FIDO2/WebAuthn registration working                                      │
│  □ SEPA sandbox integration tested                                          │
│  □ Beneficiary management CRUD complete                                     │
│                                                                              │
│  ✅ PRODUCTION READY (Verified in Months 14-15)                              │
│  □ Fraud scoring (rules-based) blocking high-risk transactions              │
│  □ 1000 TPS sustained for 1 hour                                            │
│  □ P95 latency < 200ms at 1000 TPS                                          │
│  □ Chaos experiments passed (pod failure, network issues)                   │
│  □ Security audit completed with no critical findings                        │
│  □ Documentation complete (runbook, API docs, architecture)                 │
│  □ Beta launch successful with 100 users                                    │
│                                                                              │
└─────────────────────────────────────────────────────────────────────────────┘
```

---

## 📋 What's Left After Phase 2

The following items are **NOT covered** in Phase 2 and should be planned for Phase 3+:

### Remaining for Phase 3: Scale & Compliance

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                    REMAINING WORK (PHASE 3+)                                 │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                              │
│  🔧 INFRASTRUCTURE SCALING                                                   │
│  □ Multi-node Kafka cluster (3+ brokers)                                    │
│  □ PostgreSQL read replicas                                                  │
│  □ CockroachDB migration for geo-distribution                               │
│  □ Multi-region deployment                                                   │
│  □ CDN for static assets                                                     │
│                                                                              │
│  💳 PAYMENTS EXPANSION                                                       │
│  □ SEPA production integration                                               │
│  □ SWIFT integration                                                         │
│  □ Real FX provider integration                                              │
│  □ Physical card issuance                                                    │
│  □ Apple Pay / Google Pay                                                    │
│  □ Direct debits                                                             │
│                                                                              │
│  🔐 COMPLIANCE & REGULATION                                                  │
│  □ Full PCI-DSS certification                                               │
│  □ SOC 2 Type II audit                                                       │
│  □ GDPR data export/deletion automation                                     │
│  □ AML production integration                                                │
│  □ Regulatory reporting automation                                           │
│                                                                              │
│  📱 MOBILE & UX                                                              │
│  □ Native mobile apps (iOS/Android)                                         │
│  □ Push notifications                                                        │
│  □ Biometric login on mobile                                                 │
│  □ In-app chat support                                                       │
│                                                                              │
│  🤖 ADVANCED FEATURES                                                        │
│  □ ML-based fraud detection (production)                                    │
│  □ Spending insights / categorization                                       │
│  □ Savings goals / round-ups                                                │
│  □ Crypto integration (if applicable)                                       │
│  □ Open Banking APIs (PSD2)                                                 │
│                                                                              │
│  👥 TEAM SCALING                                                             │
│  □ Microservices extraction (when team > 8 developers)                      │
│  □ Dedicated fraud team                                                      │
│  □ 24/7 on-call rotation                                                    │
│  □ Internal developer platform                                              │
│                                                                              │
└─────────────────────────────────────────────────────────────────────────────┘
```

---

## 💰 Phase 2 Cost Estimation

| Component | Monthly Cost | Notes |
|-----------|--------------|-------|
| **VPS (Hostinger KVM4)** | ~$25 | Continued from Phase 1 |
| **Kafka (lightweight)** | $0 | Self-hosted on same VPS |
| **Backups (B2)** | ~$5 | Increased storage |
| **Domain + SSL** | ~$1 | Continued from Phase 1 |
| **SEPA Sandbox** | $0 | Most providers offer free sandbox |
| **TOTAL** | **~$31/month** | |

**Phase 2 Total (8 months)**: ~$250

---

## 📊 Success Metrics

| Metric | Target | Measurement |
|--------|--------|-------------|
| **TPS Capacity** | 1000 | k6 load test |
| **P95 Latency** | <200ms | Grafana dashboard |
| **P99 Latency** | <500ms | Grafana dashboard |
| **Error Rate** | <0.1% | Prometheus metrics |
| **Uptime** | 99.9% | 30-day rolling |
| **Event Replay Time** | <5s for 10K events | Unit test |
| **Balance Cache Hit Rate** | >95% | Redis metrics |
| **Fraud Detection Rate** | >90% (test cases) | Rule engine tests |

---

*Plan created: 2025-12-24*  
*Version: 1.0*  
*Build on: Phase 1 Foundation*  
*Duration: 8 months (Months 8-15)*
