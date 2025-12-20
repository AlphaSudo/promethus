# Month 2: Domain Model & Event Sourcing - Complete Guide 📚

> **For Fresh Graduates**: This guide explains every decision made in the account-service.
> No prior DDD or Event Sourcing knowledge required!

---

## Table of Contents

1. [Architecture: Why NOT Traditional Layers?](#1-architecture-why-not-traditional-layers)
2. [Understanding application.yml](#2-understanding-applicationyml)
3. [Java Records: Why Not Normal Classes?](#3-java-records-why-not-normal-classes)
4. [Domain Events: Sealed Interfaces & Permits](#4-domain-events-sealed-interfaces--permits)
5. [Account.java: Is It an Entity?](#5-accountjava-is-it-an-entity)
6. [Event Sourcing: The Big Picture](#6-event-sourcing-the-big-picture)
7. [Project Structure Explained](#7-project-structure-explained)

---

## 1. Architecture: Why NOT Traditional Layers?

### Traditional Layered Architecture (What You Learned in University)

```
┌─────────────────────────────────────┐
│         Controller Layer            │  ← HTTP endpoints
├─────────────────────────────────────┤
│          Service Layer              │  ← Business logic
├─────────────────────────────────────┤
│        Repository Layer             │  ← Data access
├─────────────────────────────────────┤
│           Entity Layer              │  ← JPA entities
└─────────────────────────────────────┘
```

**Problems with Traditional Layers:**
1. **Anemic Domain Model** - Entities are just data holders with getters/setters
2. **Business Logic Scattered** - Logic ends up in Services, not in the domain
3. **Coupled to Framework** - Entities have JPA annotations everywhere
4. **Hard to Test** - Need database to test business rules

### What We Use: Domain-Driven Design (DDD) + Hexagonal Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│                         API Layer                               │
│                    (Controllers, DTOs)                          │
├─────────────────────────────────────────────────────────────────┤
│                    Application Layer                            │
│              (Services, Commands, Queries)                      │
├─────────────────────────────────────────────────────────────────┤
│  ╔═══════════════════════════════════════════════════════════╗  │
│  ║                    DOMAIN LAYER                           ║  │
│  ║  ┌──────────────┐  ┌──────────────┐  ┌────────────────┐   ║  │
│  ║  │  Aggregates  │  │   Events     │  │ Value Objects  │   ║  │
│  ║  │  (Account)   │  │  (Created,   │  │ (Money,        │   ║  │
│  ║  │              │  │   Deposit,   │  │  AccountId,    │   ║  │
│  ║  │              │  │   Withdraw)  │  │  Currency)     │   ║  │
│  ║  └──────────────┘  └──────────────┘  └────────────────┘   ║  │
│  ╚═══════════════════════════════════════════════════════════╝  │
├─────────────────────────────────────────────────────────────────┤
│                   Infrastructure Layer                          │
│          (Repositories, External Services, Config)              │
└─────────────────────────────────────────────────────────────────┘
```

**Why This Is Better:**

| Aspect | Traditional | DDD + Hexagonal |
|--------|-------------|-----------------|
| Business Logic | In Services | In Domain (Account.java) |
| Testing | Needs DB | Pure Java, no DB |
| Framework Coupling | High (JPA annotations) | None (pure POJOs) |
| Code Location | "Where should this go?" | Clear ownership |

### Our Package Structure

```
com.prometheus.account/
├── domain/                 # 💎 CORE: Pure business logic, no frameworks
│   ├── model/               # Aggregates + Value Objects
│   ├── event/               # Domain Events
│   └── exception/           # Domain-specific errors
├── application/             # Use cases, orchestration (coming Week 3-4)
│   └── service/
├── infrastructure/          # Framework stuff, DB, external ( later)
│   ├── repository/
│   └── config/
└── api/                      # REST controllers, DTOs ( later)
    ├── controller/
    └── dto/
```

---

## 2. Understanding application.yml

Let's break down every section:

```yaml
spring:
  application:
    name: account-service   # Service name for discovery/logging
```

### 2.1 Virtual Threads (Java 21 Game Changer!)

```yaml
  threads:
    virtual:
      enabled: true   # 🚀 THIS IS HUGE!
```

**What are Virtual Threads?**

```
BEFORE Java 21 (Platform Threads):
┌────────────────────────────────────────────┐
│ Thread Pool (200 threads max)              │
│ ┌──────┐ ┌──────┐ ┌──────┐                 │
│ │ T1   │ │ T2   │ │ T3   │ ... (expensive) │
│ │ DB   │ │ wait │ │ wait │                 │
│ │ wait │ │      │ │      │                 │
│ └──────┘ └──────┘ └──────┘                 │
│         ↑                                  │
│     BLOCKING = THREAD WASTED               │
└────────────────────────────────────────────┘

AFTER Java 21 (Virtual Threads):
┌────────────────────────────────────────────┐
│ 1 Platform Thread can run 1000s of VTs     │
│ ┌──────┐ ┌──────┐ ┌──────┐ ┌──────┐        │
│ │ VT1  │ │ VT2  │ │ VT3  │ │ VT4  │ ...    │
│ │(wait)│ │(run) │ │(wait)│ │(run) │        │
│ └──────┘ └──────┘ └──────┘ └──────┘        │
│     ↓         ↓                            │
│  Sleeping VTs don't block platform thread! │
└────────────────────────────────────────────┘
```

**Why It Matters for Banking:**
- Database queries: 10ms wait? Other VTs run!
- Redis calls: Network latency? No problem!
- Handle 10,000+ concurrent requests easily

### 2.2 Database Configuration

```yaml
  datasource:
    url: jdbc:postgresql://${DB_HOST:localhost}:${DB_PORT:15432}/${DB_NAME:prometheus}
    username: ${DB_USER:prometheus}
    password: ${DB_PASSWORD:local-dev-password-123}
```

**What is `${DB_HOST:localhost}`?**

```java
// This syntax means:
// 1. Look for environment variable DB_HOST
// 2. If not found, use "localhost" as default

// In production:
DB_HOST=postgres.production.internal  → uses this

// In local development:
DB_HOST not set → uses "localhost"
```

**Why port 15432 not 5432?**
- Our k3d cluster maps `15432 → 5432` inside the cluster
- This lets you connect from your Windows machine

### 2.3 JPA Configuration

```yaml
  jpa:
    hibernate:
      ddl-auto: validate   # DON'T auto-create tables!
    open-in-view: false    # Prevent lazy loading issues
```

**ddl-auto options:**

| Value | What It Does | When to Use |
|-------|--------------|-------------|
| `create` | DROP + CREATE tables | Never in real apps! |
| `update` | Modify existing tables | Dangerous in production |
| `validate` | Check schema matches | ✅ Safe for production |
| `none` | Do nothing | When using Flyway (we do!) |

**Why `validate`?** 
- Flyway manages our schema (migrations)
- Hibernate just validates it matches our entities

### 2.4 Flyway (Database Migrations)

```yaml
  flyway:
    enabled: true
    locations: classpath:db/migration
    baseline-on-migrate: true
```

**What is Flyway?**

Instead of manually running SQL, Flyway:
1. Looks in `db/migration` folder
2. Runs scripts in order: `V1__`, `V2__`, `V3__`
3. Tracks what's already run
4. Never runs the same migration twice

```
db/migration/
├── V1__Create_events_table.sql      ← Runs first
├── V2__Add_indexes.sql              ← Runs second
└── V3__Add_new_column.sql           ← Runs third
```

### 2.5 Redis (Caching)

```yaml
  data:
    redis:
      host: ${REDIS_HOST:localhost}
      port: ${REDIS_PORT:6379}
```

**Why Redis?**
- Account balance lookups: 0.1ms vs 10ms from DB
- Session storage
- Rate limiting

### 2.6 Security (Keycloak OAuth2)

```yaml
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: ${KEYCLOAK_ISSUER_URI:http://localhost:8081/realms/prometheus}
```

**What does this do?**
1. Every request needs a JWT token
2. Token must be signed by Keycloak
3. `issuer-uri` tells Spring where to get public keys for verification

```
Client → [JWT Token] → Account Service → [Verify with Keycloak] → ✅ or ❌
```

---

## 3. Java Records: Why Not Normal Classes?

### What is a Record?

A **record** is a special class in Java 14+ for immutable data:

```java
// This record...
public record Money(BigDecimal amount, Currency currency) { }

// Is equivalent to this class (60+ lines!)
public final class Money {
    private final BigDecimal amount;
    private final Currency currency;
    
    public Money(BigDecimal amount, Currency currency) {
        this.amount = amount;
        this.currency = currency;
    }
    
    public BigDecimal amount() { return amount; }
    public Currency currency() { return currency; }
    
    @Override
    public boolean equals(Object o) { /* ... */ }
    
    @Override
    public int hashCode() { /* ... */ }
    
    @Override
    public String toString() { /* ... */ }
}
```

### Records CAN Have Methods!

```java
public record Money(BigDecimal amount, Currency currency) {
    
    // ✅ Validation in "compact constructor"
    public Money {
        Objects.requireNonNull(amount, "Amount cannot be null");
        Objects.requireNonNull(currency, "Currency cannot be null");
    }
    
    // ✅ Static factory methods
    public static Money of(String amount, Currency currency) {
        return new Money(new BigDecimal(amount), currency);
    }
    
    // ✅ Instance methods
    public Money add(Money other) {
        return new Money(this.amount.add(other.amount), this.currency);
    }
    
    // ✅ Custom toString
    @Override
    public String toString() {
        return currency.getSymbol() + amount.toPlainString();
    }
}
```

### Why Records for Value Objects?

| Feature | Records | Regular Classes |
|---------|---------|-----------------|
| Immutable by default | ✅ Yes | ❌ Must add `final` |
| `equals()` by value | ✅ Auto-generated | ❌ Must write manually |
| `hashCode()` | ✅ Auto-generated | ❌ Must write manually |
| Less boilerplate | ✅ 1-2 lines | ❌ 60+ lines |
| Thread-safe | ✅ Immutable = safe | ❌ Depends on implementation |

### When NOT to Use Records?

- When you need inheritance (records are final)
- When you need mutable state
- For JPA entities (they need setters, proxies)

---

## 4. Domain Events: Sealed Interfaces & Permits

### What is a Domain Event?

A Domain Event is a **fact that happened** in your system:

```
❌ Commands (requests): "Please deposit $100"
✅ Events (facts):      "Money was deposited: $100"
```

**Events are:**
- Past tense (things that HAPPENED)
- Immutable (facts don't change)
- Named from business perspective

### Our Event Hierarchy

```java
public sealed interface DomainEvent 
    permits AccountCreatedEvent, MoneyDepositedEvent, 
            MoneyWithdrawnEvent, AccountClosedEvent {
    
    UUID eventId();
    Instant occurredAt();
    int version();
    UUID aggregateId();
}
```

### Why `sealed`?

**Sealed interfaces** (Java 17+) restrict which classes can implement them:

```java
// SEALED: Only specific classes can implement
public sealed interface DomainEvent 
    permits AccountCreatedEvent, MoneyDepositedEvent, 
            MoneyWithdrawnEvent, AccountClosedEvent { }

// REGULAR: Anyone can implement
public interface DomainEvent { }  // Any class in any package can implement
```

**Why do we want this restriction?**

```java
// With sealed, we can use exhaustive pattern matching:
private void applyEvent(DomainEvent event) {
    switch (event) {
        case AccountCreatedEvent e -> { /* handle */ }
        case MoneyDepositedEvent e -> { /* handle */ }
        case MoneyWithdrawnEvent e -> { /* handle */ }
        case AccountClosedEvent e -> { /* handle */ }
        // Compiler GUARANTEES all cases covered!
        // No need for 'default' case
    }
}
```

**Benefits:**

| Without sealed | With sealed |
|---------------|-------------|
| Someone adds new event type | Compiler ERROR: "missing case" |
| Forgot to handle an event? | Compiler catches it! |
| Runtime bugs | Compile-time safety |

### What does `permits` mean?

```java
public sealed interface DomainEvent 
    permits AccountCreatedEvent,    // ← These classes
            MoneyDepositedEvent,    //   can implement
            MoneyWithdrawnEvent,    //   DomainEvent
            AccountClosedEvent { }  // ← No one else can!
```

It's like a whitelist: only the listed classes can implement this interface.

---

## 5. Account.java: Is It an Entity?

### Short Answer: NO! It's an **Aggregate**

### Entity vs Aggregate (DDD Concepts)

```
┌─────────────────────────────────────────────────────────────┐
│                      AGGREGATE ROOT                          │
│  ┌─────────────────────────────────────────────────────┐    │
│  │                    Account                          │    │
│  │  ┌──────────┐  ┌──────────┐  ┌──────────────────┐   │    │
│  │  │ balance  │  │ status   │  │ uncommittedEvents│   │    │
│  │  └──────────┘  └──────────┘  └──────────────────┘   │    │
│  │                                                     │    │
│  │  Commands:     Events:          Invariants:        │    │
│  │  deposit()     Applied when     "Balance >= 0"     │    │
│  │  withdraw()    commands         "Active account"   │    │
│  │  close()       succeed                             │    │
│  └─────────────────────────────────────────────────────┘    │
│                                                              │
│  Consistency Boundary: All changes go through Account        │
└──────────────────────────────────────────────────────────────┘
```

### Why No JPA Annotations?

```java
// Traditional JPA Entity (coupled to database):
@Entity
@Table(name = "accounts")
public class Account {
    @Id
    @GeneratedValue
    private UUID id;
    
    @Column(nullable = false)
    private BigDecimal balance;
    
    @Enumerated(EnumType.STRING)
    private AccountStatus status;
    
    // Getters, Setters (mutable!)
}
```

```java
// Our Event-Sourced Aggregate (pure Java):
public class Account {
    private AccountId id;
    private Money balance;
    private AccountStatus status;
    
    // NO ANNOTATIONS!
    // NO SETTERS!
    // State changes ONLY through events!
}
```

### Why This Is Better:

| JPA Entity | Event-Sourced Aggregate |
|------------|------------------------|
| State in DB | State from events |
| "Current balance: $500" | "Deposited $1000, Withdrew $500" |
| Lost audit history | Complete history preserved |
| Database-coupled | Pure Java, any storage |
| Test needs DB | Test with just Java |

### How State Changes Work

```java
// ❌ WRONG (JPA style):
account.setBalance(account.getBalance().add(amount));  // Direct mutation

// ✅ CORRECT (Event Sourcing):
public void deposit(Money amount, String transactionId, String description) {
    // 1. Validate business rules
    validateAccountActive();
    validatePositiveAmount(amount);
    
    // 2. Create event (fact)
    var event = MoneyDepositedEvent.create(this.id, amount, transactionId, description);
    
    // 3. Apply event (mutate state)
    apply(event);  // This adds to uncommittedEvents list
}

private void applyEvent(DomainEvent event) {
    switch (event) {
        case MoneyDepositedEvent e -> {
            this.balance = this.balance.add(depositAmount);  // State mutation here
        }
        // ...
    }
}
```

---

## 6. Event Sourcing: The Big Picture

### Traditional CRUD vs Event Sourcing

```
CRUD (Create, Read, Update, Delete):
┌─────────────────────────────────────┐
│           accounts table            │
│  ┌─────────────────────────────┐    │
│  │ id: 123                     │    │
│  │ balance: 500.00  ← CURRENT  │    │← Only current state
│  │ status: ACTIVE              │    │
│  └─────────────────────────────┘    │
└─────────────────────────────────────┘
  ↑
  What happened to get here? 🤷

EVENT SOURCING:
┌─────────────────────────────────────┐
│           events table              │
│  ┌─────────────────────────────┐    │
│  │ AccountCreated: id=123      │    │
│  │ MoneyDeposited: +1000       │    │← Full history!
│  │ MoneyWithdrawn: -300        │    │
│  │ MoneyWithdrawn: -200        │    │
│  │                             │    │
│  │ Current balance = 500 ✓    │    │
│  └─────────────────────────────┘    │
└─────────────────────────────────────┘
  ↑
  Complete audit trail! 📝
```

### Why Event Sourcing for Banking?

| Requirement | CRUD | Event Sourcing |
|-------------|------|----------------|
| Audit trail | Custom logging | ✅ Built-in |
| "What was balance on Jan 1?" | Can't answer | ✅ Replay events |
| Debug a bug | "What happened?" | ✅ Replay sequence |
| Compliance | Add-on effort | ✅ Natural fit |
| Undo operation | Delete/update | ✅ Add compensating event |

### How Reconstitution Works

```java
// Loading an account:

// 1. Get all events for this account from database
List<DomainEvent> events = eventStore.getEvents(accountId);
// events = [Created, Deposit $1000, Withdraw $300, Withdraw $200]

// 2. Create empty account
Account account = new Account();

// 3. Replay each event
for (DomainEvent event : events) {
    account.applyEvent(event);
}
// After replay: balance = $500

// This is Account.reconstitute()!
```

---

## 7. Project Structure Explained

```
services/account-service/
│
├── build.gradle.kts          # Dependencies + Java 21 config
├── settings.gradle.kts       # Project name
├── Dockerfile.dev            # For local k8s development
│
└── src/main/
    ├── java/com/prometheus/account/
    │   │
    │   ├── AccountServiceApplication.java    # Spring Boot entry point
    │   │
    │   └── domain/                           # 💎 PURE BUSINESS LOGIC
    │       │
    │       ├── model/                        # Aggregates + Value Objects
    │       │   ├── Account.java              # The star of the show!
    │       │   ├── AccountId.java            # UUID wrapper
    │       │   ├── AccountStatus.java        # ACTIVE/CLOSED/SUSPENDED
    │       │   ├── Currency.java             # USD/EUR/EGP/etc
    │       │   └── Money.java                # Amount + Currency
    │       │
    │       ├── event/                        # Things that happened
    │       │   ├── DomainEvent.java          # Sealed interface
    │       │   ├── AccountCreatedEvent.java
    │       │   ├── MoneyDepositedEvent.java
    │       │   ├── MoneyWithdrawnEvent.java
    │       │   └── AccountClosedEvent.java
    │       │
    │       └── exception/                    # Domain errors
    │           ├── DomainException.java      # Base class
    │           ├── InsufficientBalanceException.java
    │           ├── AccountNotActiveException.java
    │           ├── AccountNotFoundException.java
    │           ├── CurrencyMismatchException.java
    │           └── InvalidAmountException.java
    │
    └── resources/
        ├── application.yml                   # All config
        └── db/migration/
            └── V1__Create_events_table.sql   # Flyway migration
```

### What's Coming in Week 3-4?

```
domain/
    └── service/                   # Domain services (if needed)
        
application/                       # USE CASES
    └── service/
        └── AccountService.java    # deposit(), withdraw(), etc
        
infrastructure/                    # EXTERNAL STUFF
    ├── repository/
    │   ├── EventStoreRepository.java    # Save/load events
    │   └── BalanceCacheRepository.java  # Redis cache
    └── config/
        └── VirtualThreadConfig.java     # Java 21 config
        
api/                               # HTTP LAYER
    ├── controller/
    │   └── AccountController.java       # REST endpoints
    └── dto/
        ├── CreateAccountRequest.java
        └── DepositRequest.java
```

---

## Quick Reference Card

### Value Objects = Immutable, Defined by Value
```java
Money m1 = Money.of("100", Currency.USD);
Money m2 = Money.of("100", Currency.USD);
m1.equals(m2);  // true! Same value = same object
```

### Aggregates = Consistency Boundary
```java
Account account = Account.create("owner-123", Currency.USD, "SAVINGS");
account.deposit(money, "tx-1", "Salary");  // Validates, creates event
List<DomainEvent> events = account.getUncommittedEvents();  // Get for saving
```

### Events = Facts That Happened
```java
switch (event) {
    case AccountCreatedEvent e -> // handle creation
    case MoneyDepositedEvent e -> // handle deposit
    // Compiler ensures all cases handled!
}
```

### Records = Immutable Data + Less Code
```java
public record AccountId(UUID value) {
    public static AccountId generate() {
        return new AccountId(UUID.randomUUID());
    }
}
```

---

## Further Reading

- **Domain-Driven Design** (Eric Evans) - The "Blue Book"
- **Implementing Domain-Driven Design** (Vaughn Vernon) - The "Red Book"
- **Event Sourcing** (Martin Fowler) - https://martinfowler.com/eaaDev/EventSourcing.html
- **Java Records** - https://docs.oracle.com/en/java/javase/21/language/records.html
- **Sealed Classes** - https://docs.oracle.com/en/java/javase/21/language/sealed-classes-and-interfaces.html

---

# Week 3-4: Infrastructure & Application Layer 🏗️

Now that we have the domain model (Week 1-2), let's add the layers that connect it to the outside world.

---

## 8. Event Store Repository: Saving Events to PostgreSQL

### What is the Event Store?

The Event Store is where we persist domain events. Think of it as a **write-ahead log** for your business logic.

```
┌────────────────────────────────────────────────────────────────┐
│                        Event Store                             │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ id │ aggregate_id │ event_type      │ event_data  │ ver  │  │
│  ├────┼──────────────┼─────────────────┼─────────────┼──────┤  │
│  │ 1  │ abc-123      │ AccountCreated  │ {owner:...} │  1   │  │
│  │ 2  │ abc-123      │ MoneyDeposited  │ {amt:1000}  │  2   │  │
│  │ 3  │ abc-123      │ MoneyWithdrawn  │ {amt:200}   │  3   │  │
│  │ 4  │ xyz-789      │ AccountCreated  │ {owner:...} │  1   │  │
│  └──────────────────────────────────────────────────────────┘  │
│         ↑                                                      │
│     Events are APPEND-ONLY (never updated/deleted)             │
└────────────────────────────────────────────────────────────────┘
```

### Interface vs Implementation (Hexagonal Architecture)

```java
// INTERFACE (Port) - defines WHAT we need
public interface EventStoreRepository {
    void save(Account account);
    Account load(AccountId accountId);
    boolean exists(AccountId accountId);
}

// IMPLEMENTATION (Adapter) - defines HOW we do it
@Repository
public class JdbcEventStoreRepository implements EventStoreRepository {
    private final JdbcTemplate jdbc;
    // ... actual PostgreSQL calls
}
```

**Why separate interface from implementation?**

| Benefit | Explanation |
|---------|-------------|
| **Testability** | Use mock in tests, real DB in production |
| **Flexibility** | Could switch to EventStoreDB, MongoDB, etc. |
| **Clean Dependencies** | Domain doesn't know about JDBC |

### Optimistic Concurrency Control

**Problem:** Two users try to withdraw $500 from an account with $500 balance simultaneously.

```
User A: Load account (version=3, balance=$500)
User B: Load account (version=3, balance=$500)
User A: Withdraw $500 → Save with version=4 ✅
User B: Withdraw $500 → Try to save with version=4... 💥 CONFLICT!
```

**Solution:** Unique constraint on `(aggregate_id, version)`

```sql
-- This prevents two events with same version for same account
CONSTRAINT uq_aggregate_version UNIQUE (aggregate_id, aggregate_type, version)
```

```java
// In JdbcEventStoreRepository:
try {
    insertEvent(event, currentVersion);
} catch (DuplicateKeyException e) {
    throw new ConcurrentModificationException(
        "Account was modified by another transaction"
    );
}
```

### JSON Serialization

Events are stored as JSONB in PostgreSQL:

```java
String eventData = objectMapper.writeValueAsString(event);

jdbc.update("""
    INSERT INTO events (event_id, aggregate_id, event_type, event_data, version, occurred_at)
    VALUES (?, ?, ?, ?::jsonb, ?, ?)
    """,
    event.eventId(),
    event.aggregateId(),
    "Account",
    event.eventType(),
    eventData,  // ← JSON string
    sequenceVersion,
    Timestamp.from(event.occurredAt())
);
```

**Why JSONB?**
- Queryable (can search inside JSON)
- Compressed storage
- No schema changes needed for event structure changes

---

## 9. Redis Balance Cache: Sub-millisecond Reads

### Why Cache?

```
WITHOUT CACHE:
Request → Load 100 events → Replay → Calculate balance → Return
Time: 10-50ms

WITH CACHE:
Request → Check Redis → Return cached balance
Time: 0.1-1ms ✨
```

### Cache Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│                         AccountService                          │
│                                                                 │
│  getBalance(accountId):                                         │
│    1. Check cache first (fast path)                             │
│    2. If miss → load from event store (slow path)               │
│    3. Update cache                                              │
│    4. Return balance                                            │
└─────────────────────────────────────────────────────────────────┘
                 │                              │
                 ▼                              ▼
        ┌───────────────┐              ┌───────────────┐
        │     Redis     │              │  PostgreSQL   │
        │   (0.1ms)     │              │   (10ms)      │
        │               │              │               │
        │ balance:abc → │              │ events table  │
        │ {amt:500,USD} │              │               │
        └───────────────┘              └───────────────┘
```

### Cache Invalidation

**Rule:** Update cache on every write operation.

```java
// In AccountService:
public DepositResponse deposit(DepositCommand command) {
    Account account = eventStore.load(command.accountId());
    account.deposit(command.amount(), ...);
    eventStore.save(account);
    
    // 👇 Update cache with new balance
    balanceCache.cache(account.getId(), account.getBalance());
    
    return new DepositResponse(...);
}
```

### TTL (Time To Live)

```java
private static final Duration CACHE_TTL = Duration.ofMinutes(30);

public void cache(AccountId accountId, Money balance) {
    redis.opsForValue().set(key, value, CACHE_TTL);
    //                                  ↑ Auto-expire after 30 min
}
```

**Why TTL?**
- Prevents stale data if cache update fails
- Limits memory usage
- Forces periodic refresh from source of truth

---

## 10. Idempotency Service: Exactly-Once Semantics

### The Problem

```
User clicks "Transfer $100" button
Network glitch → No response
User clicks again (thinking it didn't work)

WITHOUT IDEMPOTENCY:
Transfer #1: $100 sent ✅
Transfer #2: $100 sent ✅  ← DUPLICATE! User lost $200!

WITH IDEMPOTENCY:
Transfer #1: $100 sent ✅
Transfer #2: "Already processed" ← Same transaction ID
```

### How It Works

```java
public <T> T executeOnce(String idempotencyKey, Supplier<T> operation) {
    // 1. Check if already processed
    if (isProcessed(idempotencyKey)) {
        return getCachedResult(idempotencyKey);
    }
    
    // 2. Execute operation
    T result = operation.get();
    
    // 3. Cache result for future duplicate requests
    cacheResult(idempotencyKey, result);
    
    return result;
}
```

### Usage in AccountService

```java
public DepositResponse deposit(DepositCommand command) {
    return idempotency.executeOnce(command.transactionId(), () -> {
        // This code runs AT MOST ONCE for each transactionId
        Account account = eventStore.load(command.accountId());
        account.deposit(command.amount(), command.transactionId(), ...);
        eventStore.save(account);
        return new DepositResponse(...);
    });
}
```

### Database Schema

```sql
CREATE TABLE idempotency_keys (
    idempotency_key VARCHAR(255) NOT NULL UNIQUE,  -- "tx-12345"
    response_data   JSONB,                          -- Cached result
    expires_at      TIMESTAMP WITH TIME ZONE        -- Auto-cleanup
);
```

---

## 11. AccountService: Application Layer

### What Does the Application Layer Do?

```
┌─────────────────────────────────────────────────────────────────┐
│                    Application Layer                            │
│                                                                 │
│  • Receives commands from API layer                             │
│  • Loads aggregates from repositories                           │
│  • Invokes domain logic (Account.deposit())                     │
│  • Persists changes to event store                              │
│  • Updates caches                                               │
│  • Returns responses                                            │
│                                                                 │
│  ❌ Does NOT contain business rules (those are in Account)      │
│  ❌ Does NOT know about HTTP/REST (that's API layer)            │
└─────────────────────────────────────────────────────────────────┘
```

### Deposit Flow Example

```java
@Transactional
public DepositResponse deposit(DepositCommand command) {
    // ① Idempotency check
    return idempotency.executeOnce(command.transactionId(), () -> {
        
        // ② Load aggregate from event store (replay events)
        Account account = eventStore.load(command.accountId());
        
        // ③ Execute domain logic (validate + create event)
        account.deposit(
            command.amount(),
            command.transactionId(),
            command.description()
        );
        
        // ④ Save new events to database
        eventStore.save(account);
        
        // ⑤ Update cache
        balanceCache.cache(account.getId(), account.getBalance());
        
        // ⑥ Return response DTO
        return new DepositResponse(
            command.accountId().toString(),
            command.transactionId(),
            command.amount(),
            account.getBalance(),
            Instant.now()
        );
    });
}
```

### Commands vs Responses

**Commands** = Input (what we want to do)
```java
public record DepositCommand(
    AccountId accountId,
    Money amount,
    String transactionId,
    String description
) {}
```

**Responses** = Output (what happened)
```java
public record DepositResponse(
    String accountId,
    String transactionId,
    Money depositedAmount,
    Money newBalance,
    Instant timestamp
) {}
```

### Why Sealed Commands?

```java
public sealed interface AccountCommand 
    permits CreateAccountCommand, DepositCommand, 
            WithdrawCommand, TransferCommand, CloseAccountCommand {}
```

Same benefits as sealed events:
- Compiler enforces handling all command types
- Clear list of all operations
- Can use in switch expressions

---

## 12. Unit Tests: Testing Without Database

### Why Our Tests Are Special

```
Traditional Tests:                    Our Tests:
┌────────────────────────┐           ┌────────────────────────┐
│ @SpringBootTest        │           │ class AccountTest {    │
│ Start container        │           │   // No Spring!        │
│ Connect to DB          │           │   // No containers!    │
│ Run migrations         │           │   // Pure Java!        │
│ Insert test data       │           │                        │
│ Run test               │           │   Account account =    │
│ Rollback               │           │     Account.create(...);│
│ Stop container         │           │   account.deposit(...);│
│                        │           │   assertThat(...);     │
│ Time: 30-60 seconds    │           │                        │
└────────────────────────┘           │ Time: 50 milliseconds  │
                                     └────────────────────────┘
```

### Test Structure (Given-When-Then)

```java
@Test
@DisplayName("should increase balance on deposit")
void shouldIncreaseBalanceOnDeposit() {
    // GIVEN: An account with zero balance
    Account account = Account.create("owner-123", Currency.USD, "SAVINGS");
    account.clearUncommittedEvents();  // Clear creation event
    Money depositAmount = Money.of("100.00", Currency.USD);
    
    // WHEN: We deposit money
    account.deposit(depositAmount, "tx-001", "Salary");
    
    // THEN: Balance increases
    assertThat(account.getBalance().amount())
        .isEqualByComparingTo(new BigDecimal("100.00"));
}
```

### Testing Business Rules

```java
@Test
@DisplayName("should reject withdrawal exceeding balance")
void shouldRejectWithdrawalExceedingBalance() {
    // GIVEN: Account with $100
    Account account = Account.create("owner-123", Currency.USD, "SAVINGS");
    account.deposit(Money.of("100.00", Currency.USD), "tx-001", "Initial");
    
    // WHEN/THEN: Trying to withdraw $150 fails
    assertThatThrownBy(() -> 
        account.withdraw(Money.of("150.00", Currency.USD), "tx-002", "Too much")
    ).isInstanceOf(InsufficientBalanceException.class)
     .hasMessageContaining("100.00")   // Current balance
     .hasMessageContaining("150.00");  // Requested amount
}
```

### Testing Event Sourcing Reconstitution

```java
@Test
@DisplayName("should reconstitute account from events")
void shouldReconstituteAccountFromEvents() {
    // GIVEN: Events that happened in the past
    AccountId accountId = AccountId.generate();
    List<DomainEvent> events = List.of(
        AccountCreatedEvent.create(accountId, "owner", Currency.USD, "SAVINGS"),
        MoneyDepositedEvent.create(accountId, Money.of("1000", Currency.USD), "tx-1", "Salary"),
        MoneyWithdrawnEvent.create(accountId, Money.of("200", Currency.USD), "tx-2", "Rent")
    );
    
    // WHEN: We reconstitute from events
    Account account = Account.reconstitute(events);
    
    // THEN: State reflects all events
    assertThat(account.getBalance().amount())
        .isEqualByComparingTo(new BigDecimal("800.00"));  // 1000 - 200
    assertThat(account.getVersion()).isEqualTo(3);
    assertThat(account.getUncommittedEvents()).isEmpty(); // Historical!
}
```

---

## 13. Complete Week 3-4 File Structure

```
services/account-service/src/main/java/com/prometheus/account/
│
├── application/                          # 🎯 USE CASE ORCHESTRATION
│   └── service/
│       ├── AccountCommand.java           # Sealed command records
│       ├── AccountResponse.java          # Response DTOs
│       └── AccountService.java           # Main service (260 lines)
│
└── infrastructure/                       # 🔧 EXTERNAL CONNECTIONS
    ├── repository/
    │   ├── EventStoreRepository.java     # Interface (port)
    │   ├── JdbcEventStoreRepository.java # PostgreSQL implementation
    │   ├── BalanceCacheRepository.java   # Interface (port)
    │   └── RedisBalanceCacheRepository.java  # Redis implementation
    └── service/
        └── IdempotencyService.java       # Exactly-once semantics

services/account-service/src/test/java/com/prometheus/account/
└── domain/model/
    ├── AccountTest.java                  # 15 test cases
    └── MoneyTest.java                    # 11 test cases
```

---

## Summary: Month 2 Complete! 🎉

| Week | What We Built | Why It Matters |
|------|---------------|----------------|
| 1-2 | Domain Model (Account, Money, Events) | Pure business logic, no framework |
| 3-4 | Event Store + Service Layer + Tests | Connect domain to real database |

### Total Code Written

| Category | Files | Lines |
|----------|-------|-------|
| Domain Model | 11 | ~600 |
| Infrastructure | 5 | ~400 |
| Application | 3 | ~350 |
| Tests | 2 | ~350 |
| **Total** | **21** | **~1700** |

### Key Patterns Used

1. **Event Sourcing** - Store events, derive state
2. **CQRS** - Commands change state, queries read cache
3. **Repository Pattern** - Abstract data access
4. **Hexagonal Architecture** - Ports and adapters
5. **Idempotency** - Exactly-once semantics
6. **Cache-Aside** - Read from cache, fallback to DB

