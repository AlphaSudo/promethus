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
├── domain/                    # 💎 CORE: Pure business logic, no frameworks
│   ├── model/                 # Aggregates + Value Objects
│   ├── event/                 # Domain Events
│   └── exception/             # Domain-specific errors
├── application/               # Use cases, orchestration (coming Week 3-4)
│   └── service/
├── infrastructure/            # Framework stuff, DB, external (coming later)
│   ├── repository/
│   └── config/
└── api/                       # REST controllers, DTOs (coming later)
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
