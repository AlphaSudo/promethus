# Core Domain Implementation Guide 💰

## Month 2-3: Domain-Driven Design with Event Sourcing

هذا الدليل يشرح تفصيلياً كيفية بناء Core Domain للمنصة المصرفية Prometheus باستخدام:
- **Domain-Driven Design (DDD)**
- **Event Sourcing**
- **Java 21 Virtual Threads**
- **CQRS Pattern**

---

## 📋 Table of Contents

1. [Architecture Overview](#architecture-overview)
2. [Month 2: Domain Model & Event Sourcing](#month-2-domain-model--event-sourcing)
3. [Month 3: Service Layer & Caching](#month-3-service-layer--caching)
4. [Month 4: API & Security](#month-4-api--security)
5. [Java 21 Virtual Threads](#java-21-virtual-threads)
6. [Testing Strategy](#testing-strategy)

---

## Architecture Overview

### High-Level Architecture

```
┌─────────────────────────────────────────────────────────────────────┐
│                          API Gateway                                │
│                    (Spring Cloud Gateway)                           │
└─────────────────────────────────────────────────────────────────────┘
                                 │
         ┌───────────────────────┼───────────────────────┐
         ▼                       ▼                       ▼
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│ Account Service │    │TransactionService│   │ Notification    │
│  (Event Sourced)│    │  (Event Sourced) │   │    Service      │
└─────────────────┘    └─────────────────┘    └─────────────────┘
         │                       │                       │
         └───────────────────────┼───────────────────────┘
                                 ▼
┌─────────────────────────────────────────────────────────────────────┐
│                         Event Store                                 │
│                        (PostgreSQL)                                 │
└─────────────────────────────────────────────────────────────────────┘
         ▲                       ▲                       ▲
         │                       │                       │
┌─────────────────┐    ┌─────────────────┐    ┌─────────────────┐
│  Balance Cache  │    │  Transaction    │    │    Keycloak     │
│     (Redis)     │    │    History      │    │   (Identity)    │
└─────────────────┘    └─────────────────┘    └─────────────────┘
```

### Project Structure

```
services/
├── account-service/
│   ├── src/main/java/com/prometheus/
│   │   ├── domain/
│   │   │   ├── model/              # Aggregates, Entities, Value Objects
│   │   │   │   ├── Account.java
│   │   │   │   ├── AccountId.java
│   │   │   │   ├── Money.java
│   │   │   │   └── Currency.java
│   │   │   ├── event/              # Domain Events
│   │   │   │   ├── AccountCreatedEvent.java
│   │   │   │   ├── MoneyDepositedEvent.java
│   │   │   │   └── MoneyWithdrawnEvent.java
│   │   │   └── service/            # Domain Services
│   │   │       └── AccountService.java
│   │   ├── infrastructure/
│   │   │   ├── repository/         # Event Store Implementation
│   │   │   │   ├── EventStoreRepository.java
│   │   │   │   └── BalanceCacheRepository.java
│   │   │   └── config/             # Configuration
│   │   │       └── VirtualThreadConfig.java
│   │   └── api/
│   │       ├── controller/         # REST Controllers
│   │       └── dto/                # Request/Response DTOs
│   ├── build.gradle.kts
│   └── Dockerfile.dev
├── transaction-service/
└── api-gateway/
```

---

## Month 2: Domain Model & Event Sourcing

### Week 1-2: Value Objects & Domain Events

#### Value Objects

Value Objects هي كائنات غير قابلة للتغيير (Immutable) تُعرّف بقيمها:

```java
// AccountId - معرف الحساب
public record AccountId(UUID value) {
    public AccountId {
        Objects.requireNonNull(value, "Account ID cannot be null");
    }
    
    public static AccountId generate() {
        return new AccountId(UUID.randomUUID());
    }
    
    public static AccountId from(String value) {
        return new AccountId(UUID.fromString(value));
    }
}
```

```java
// Money - تمثيل المبالغ المالية مع الدقة العالية
public record Money(BigDecimal amount, Currency currency) {
    
    public Money {
        // Validation
        Objects.requireNonNull(amount, "Amount cannot be null");
        Objects.requireNonNull(currency, "Currency cannot be null");
        
        if (amount.scale() > currency.getDecimalPlaces()) {
            throw new IllegalArgumentException(
                "Amount scale exceeds currency decimal places"
            );
        }
    }
    
    public static Money of(BigDecimal amount, Currency currency) {
        return new Money(amount.setScale(currency.getDecimalPlaces(), 
                         RoundingMode.HALF_UP), currency);
    }
    
    public static Money zero(Currency currency) {
        return of(BigDecimal.ZERO, currency);
    }
    
    public Money add(Money other) {
        validateSameCurrency(other);
        return new Money(this.amount.add(other.amount), this.currency);
    }
    
    public Money subtract(Money other) {
        validateSameCurrency(other);
        return new Money(this.amount.subtract(other.amount), this.currency);
    }
    
    public boolean isNegative() {
        return amount.compareTo(BigDecimal.ZERO) < 0;
    }
    
    public boolean isGreaterThan(Money other) {
        validateSameCurrency(other);
        return this.amount.compareTo(other.amount) > 0;
    }
    
    private void validateSameCurrency(Money other) {
        if (!this.currency.equals(other.currency)) {
            throw new CurrencyMismatchException(
                "Cannot operate on different currencies: " + 
                this.currency + " vs " + other.currency
            );
        }
    }
}
```

```java
// Currency - العملات المدعومة
public enum Currency {
    USD("US Dollar", 2),
    EUR("Euro", 2),
    EGP("Egyptian Pound", 2),
    SAR("Saudi Riyal", 2),
    BTC("Bitcoin", 8);
    
    private final String displayName;
    private final int decimalPlaces;
    
    Currency(String displayName, int decimalPlaces) {
        this.displayName = displayName;
        this.decimalPlaces = decimalPlaces;
    }
    
    public int getDecimalPlaces() {
        return decimalPlaces;
    }
}
```

#### Domain Events

Domain Events تسجل ما حدث في النظام:

```java
// Base Event Interface
public sealed interface DomainEvent 
    permits AccountCreatedEvent, MoneyDepositedEvent, MoneyWithdrawnEvent {
    
    UUID eventId();
    Instant occurredAt();
    int version();
}
```

```java
// AccountCreatedEvent - حدث إنشاء حساب جديد
public record AccountCreatedEvent(
    UUID eventId,
    Instant occurredAt,
    int version,
    AccountId accountId,
    String ownerId,
    Currency currency
) implements DomainEvent {
    
    public static final int CURRENT_VERSION = 1;
    
    public AccountCreatedEvent {
        Objects.requireNonNull(eventId);
        Objects.requireNonNull(occurredAt);
        Objects.requireNonNull(accountId);
        Objects.requireNonNull(ownerId);
        Objects.requireNonNull(currency);
    }
    
    public static AccountCreatedEvent create(
            AccountId accountId, 
            String ownerId, 
            Currency currency) {
        return new AccountCreatedEvent(
            UUID.randomUUID(),
            Instant.now(),
            CURRENT_VERSION,
            accountId,
            ownerId,
            currency
        );
    }
}
```

```java
// MoneyDepositedEvent - حدث إيداع
public record MoneyDepositedEvent(
    UUID eventId,
    Instant occurredAt,
    int version,
    AccountId accountId,
    Money amount,
    String transactionId,
    String description
) implements DomainEvent {
    
    public static final int CURRENT_VERSION = 1;
}
```

```java
// MoneyWithdrawnEvent - حدث سحب
public record MoneyWithdrawnEvent(
    UUID eventId,
    Instant occurredAt,
    int version,
    AccountId accountId,
    Money amount,
    String transactionId,
    String description
) implements DomainEvent {
    
    public static final int CURRENT_VERSION = 1;
}
```

---

### Week 3-4: Account Aggregate & Event Sourcing

#### Account Aggregate

الـ Aggregate هو الحد الأساسي للتناسق (Consistency Boundary):

```java
/**
 * Account Aggregate - Event Sourced
 * 
 * الحساب هو Aggregate Root يحتوي على:
 * - الحالة الحالية (current state)
 * - الأحداث غير المحفوظة (uncommitted events)
 * - منطق التحقق من الـ invariants
 */
public class Account extends AggregateRoot<AccountId> {
    
    private AccountId id;
    private String ownerId;
    private Money balance;
    private AccountStatus status;
    private long version;
    
    // ═══════════════════════════════════════════════════════════════
    // FACTORY METHODS
    // ═══════════════════════════════════════════════════════════════
    
    /**
     * إنشاء حساب جديد
     */
    public static Account create(String ownerId, Currency currency) {
        var account = new Account();
        
        // Apply the creation event
        account.apply(AccountCreatedEvent.create(
            AccountId.generate(),
            ownerId,
            currency
        ));
        
        return account;
    }
    
    /**
     * إعادة بناء الحساب من الأحداث (Event Sourcing)
     */
    public static Account reconstitute(List<DomainEvent> events) {
        var account = new Account();
        events.forEach(account::applyEvent);
        account.clearUncommittedEvents();
        return account;
    }
    
    // ═══════════════════════════════════════════════════════════════
    // COMMANDS (Business Operations)
    // ═══════════════════════════════════════════════════════════════
    
    /**
     * إيداع مبلغ في الحساب
     */
    public void deposit(Money amount, String transactionId, String description) {
        // Validate invariants
        validateAccountActive();
        validatePositiveAmount(amount);
        validateSameCurrency(amount);
        
        // Apply the event
        apply(new MoneyDepositedEvent(
            UUID.randomUUID(),
            Instant.now(),
            MoneyDepositedEvent.CURRENT_VERSION,
            this.id,
            amount,
            transactionId,
            description
        ));
    }
    
    /**
     * سحب مبلغ من الحساب
     */
    public void withdraw(Money amount, String transactionId, String description) {
        // Validate invariants
        validateAccountActive();
        validatePositiveAmount(amount);
        validateSameCurrency(amount);
        validateSufficientBalance(amount);
        
        // Apply the event
        apply(new MoneyWithdrawnEvent(
            UUID.randomUUID(),
            Instant.now(),
            MoneyWithdrawnEvent.CURRENT_VERSION,
            this.id,
            amount,
            transactionId,
            description
        ));
    }
    
    // ═══════════════════════════════════════════════════════════════
    // EVENT HANDLERS (State Mutation)
    // ═══════════════════════════════════════════════════════════════
    
    @Override
    protected void applyEvent(DomainEvent event) {
        switch (event) {
            case AccountCreatedEvent e -> {
                this.id = e.accountId();
                this.ownerId = e.ownerId();
                this.balance = Money.zero(e.currency());
                this.status = AccountStatus.ACTIVE;
            }
            case MoneyDepositedEvent e -> {
                this.balance = this.balance.add(e.amount());
            }
            case MoneyWithdrawnEvent e -> {
                this.balance = this.balance.subtract(e.amount());
            }
        }
        this.version++;
    }
    
    // ═══════════════════════════════════════════════════════════════
    // INVARIANT VALIDATION
    // ═══════════════════════════════════════════════════════════════
    
    private void validateAccountActive() {
        if (status != AccountStatus.ACTIVE) {
            throw new AccountNotActiveException(id);
        }
    }
    
    private void validatePositiveAmount(Money amount) {
        if (amount.isNegative() || amount.amount().equals(BigDecimal.ZERO)) {
            throw new InvalidAmountException("Amount must be positive");
        }
    }
    
    private void validateSameCurrency(Money amount) {
        if (!amount.currency().equals(balance.currency())) {
            throw new CurrencyMismatchException(
                "Expected " + balance.currency() + 
                " but got " + amount.currency()
            );
        }
    }
    
    private void validateSufficientBalance(Money amount) {
        if (amount.isGreaterThan(balance)) {
            throw new InsufficientBalanceException(id, balance, amount);
        }
    }
    
    // Getters
    public AccountId getId() { return id; }
    public Money getBalance() { return balance; }
    public long getVersion() { return version; }
}
```

#### Event Store Repository

```java
/**
 * Event Store Repository - PostgreSQL Implementation
 * 
 * يحفظ الأحداث في جدول PostgreSQL مع دعم:
 * - Optimistic Concurrency Control
 * - Event Versioning
 * - Snapshots
 */
@Repository
public class EventStoreRepository {
    
    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper;
    
    public void save(Account account) {
        var events = account.getUncommittedEvents();
        
        // Optimistic concurrency check
        long expectedVersion = account.getVersion() - events.size();
        long actualVersion = getCurrentVersion(account.getId());
        
        if (actualVersion != expectedVersion) {
            throw new ConcurrentModificationException(
                "Account was modified by another transaction"
            );
        }
        
        // Save events
        for (DomainEvent event : events) {
            jdbc.update("""
                INSERT INTO events 
                (event_id, aggregate_id, aggregate_type, event_type, 
                 event_data, version, occurred_at)
                VALUES (?, ?, ?, ?, ?::jsonb, ?, ?)
                """,
                event.eventId(),
                account.getId().value(),
                "Account",
                event.getClass().getSimpleName(),
                objectMapper.writeValueAsString(event),
                event.version(),
                event.occurredAt()
            );
        }
        
        // Create snapshot if threshold reached
        if (account.getVersion() % SNAPSHOT_THRESHOLD == 0) {
            saveSnapshot(account);
        }
        
        account.clearUncommittedEvents();
    }
    
    public Account load(AccountId accountId) {
        // Try to load from snapshot first
        Optional<AccountSnapshot> snapshot = loadLatestSnapshot(accountId);
        
        List<DomainEvent> events;
        if (snapshot.isPresent()) {
            // Load events after snapshot
            events = loadEventsAfterVersion(accountId, snapshot.get().version());
            return Account.reconstituteFromSnapshot(snapshot.get(), events);
        } else {
            // Load all events
            events = loadAllEvents(accountId);
            return Account.reconstitute(events);
        }
    }
}
```

---

## Month 3: Service Layer & Caching

### Week 1-2: Account Service

```java
/**
 * Account Service - Application Layer
 * 
 * يستخدم Virtual Threads لـ I/O operations
 */
@Service
@Transactional
public class AccountService {
    
    private final EventStoreRepository eventStore;
    private final BalanceCacheRepository balanceCache;
    private final IdempotencyService idempotency;
    
    /**
     * إنشاء حساب جديد
     */
    public AccountCreatedResponse createAccount(CreateAccountCommand cmd) {
        // Create account aggregate
        var account = Account.create(cmd.ownerId(), cmd.currency());
        
        // Save to event store
        eventStore.save(account);
        
        // Update cache
        balanceCache.cache(account.getId(), account.getBalance());
        
        return new AccountCreatedResponse(
            account.getId().value().toString(),
            account.getBalance()
        );
    }
    
    /**
     * إيداع مبلغ - مع Idempotency
     */
    public DepositResponse deposit(DepositCommand cmd) {
        // Check idempotency
        return idempotency.executeOnce(cmd.transactionId(), () -> {
            var account = eventStore.load(cmd.accountId());
            
            account.deposit(
                cmd.amount(),
                cmd.transactionId(),
                cmd.description()
            );
            
            eventStore.save(account);
            balanceCache.cache(account.getId(), account.getBalance());
            
            return new DepositResponse(
                account.getBalance(),
                cmd.transactionId()
            );
        });
    }
    
    /**
     * الحصول على الرصيد - من الـ Cache أو Event Store
     */
    public Money getBalance(AccountId accountId) {
        // Try cache first (fast path)
        return balanceCache.getBalance(accountId)
            .orElseGet(() -> {
                // Cache miss - load from event store
                var account = eventStore.load(accountId);
                balanceCache.cache(accountId, account.getBalance());
                return account.getBalance();
            });
    }
    
    /**
     * الحصول على الرصيد في وقت معين (Time Travel Query)
     */
    public Money getBalanceAtTime(AccountId accountId, Instant atTime) {
        List<DomainEvent> events = eventStore.loadEventsUntil(accountId, atTime);
        var account = Account.reconstitute(events);
        return account.getBalance();
    }
}
```

### Week 3-4: Redis Caching

```java
/**
 * Balance Cache Repository - Redis Implementation
 */
@Repository
public class BalanceCacheRepository {
    
    private final RedisTemplate<String, String> redis;
    private final ObjectMapper objectMapper;
    
    private static final Duration CACHE_TTL = Duration.ofMinutes(30);
    
    public void cache(AccountId accountId, Money balance) {
        String key = buildKey(accountId);
        String value = objectMapper.writeValueAsString(balance);
        redis.opsForValue().set(key, value, CACHE_TTL);
    }
    
    public Optional<Money> getBalance(AccountId accountId) {
        String key = buildKey(accountId);
        String value = redis.opsForValue().get(key);
        
        if (value == null) {
            return Optional.empty();
        }
        
        return Optional.of(objectMapper.readValue(value, Money.class));
    }
    
    public void invalidate(AccountId accountId) {
        redis.delete(buildKey(accountId));
    }
    
    private String buildKey(AccountId accountId) {
        return "balance:" + accountId.value().toString();
    }
}
```

---

## Java 21 Virtual Threads

### لماذا Virtual Threads؟

```
Traditional Threads:
┌─────────────┐     ┌─────────────┐     ┌─────────────┐
│ Platform    │     │ Platform    │     │ Platform    │
│ Thread 1    │     │ Thread 2    │     │ Thread 3    │
│ (blocked on │     │ (blocked on │     │ (blocked on │
│  database)  │     │   Redis)    │     │  HTTP call) │
└─────────────┘     └─────────────┘     └─────────────┘
      ↓                   ↓                   ↓
   WASTED!             WASTED!             WASTED!

Virtual Threads:
┌─────────────────────────────────────────────────────┐
│                   Platform Thread                   │
│  ┌──────────┐  ┌──────────┐  ┌──────────┐          │
│  │ Virtual  │  │ Virtual  │  │ Virtual  │  ...     │
│  │Thread 1  │  │Thread 2  │  │Thread 3  │          │
│  │(waiting) │  │(running) │  │(waiting) │          │
│  └──────────┘  └──────────┘  └──────────┘          │
└─────────────────────────────────────────────────────┘
                       ↓
                  EFFICIENT!
```

### Configuration

```java
@Configuration
@EnableAsync
public class VirtualThreadConfig {
    
    @Bean
    public AsyncTaskExecutor applicationTaskExecutor() {
        return new TaskExecutorAdapter(
            Executors.newVirtualThreadPerTaskExecutor()
        );
    }
    
    @Bean
    public TomcatProtocolHandlerCustomizer<?> 
            protocolHandlerVirtualThreadExecutorCustomizer() {
        return handler -> handler.setExecutor(
            Executors.newVirtualThreadPerTaskExecutor()
        );
    }
}
```

### Benefits for Banking Platform

| Feature | Benefit |
|---------|---------|
| Database Queries | كل query يشغل virtual thread بدلاً من platform thread |
| Redis Cache | أداء عالي مع كود بسيط |
| Keycloak Auth | Token validation لا يحجب الـ threads الأخرى |
| Event Sourcing | Event loading طبيعياً I/O-bound |
| Concurrency | 10,000+ requests بدون thread pool exhaustion |

---

## Testing Strategy

### Unit Tests

```java
@Test
void shouldCreateAccountWithZeroBalance() {
    var account = Account.create("owner-123", Currency.USD);
    
    assertThat(account.getBalance()).isEqualTo(Money.zero(Currency.USD));
    assertThat(account.getUncommittedEvents()).hasSize(1);
    assertThat(account.getUncommittedEvents().get(0))
        .isInstanceOf(AccountCreatedEvent.class);
}

@Test
void shouldRejectWithdrawalExceedingBalance() {
    var account = Account.create("owner-123", Currency.USD);
    account.deposit(Money.of(new BigDecimal("100"), Currency.USD), 
                    "tx-1", "Initial deposit");
    
    assertThatThrownBy(() -> 
        account.withdraw(Money.of(new BigDecimal("150"), Currency.USD), 
                        "tx-2", "Withdrawal")
    ).isInstanceOf(InsufficientBalanceException.class);
}
```

### Integration Tests with Testcontainers

```java
@SpringBootTest
@Testcontainers
class AccountServiceIntegrationTest {
    
    @Container
    static PostgreSQLContainer<?> postgres = 
        new PostgreSQLContainer<>("postgres:16-alpine");
    
    @Container
    static GenericContainer<?> redis = 
        new GenericContainer<>("redis:7-alpine")
            .withExposedPorts(6379);
    
    @Autowired
    private AccountService accountService;
    
    @Test
    void shouldPersistAndReloadAccount() {
        // Create account
        var response = accountService.createAccount(
            new CreateAccountCommand("owner-123", Currency.USD)
        );
        
        // Deposit
        accountService.deposit(new DepositCommand(
            AccountId.from(response.accountId()),
            Money.of(new BigDecimal("1000"), Currency.USD),
            "tx-1",
            "Salary"
        ));
        
        // Verify balance
        var balance = accountService.getBalance(
            AccountId.from(response.accountId())
        );
        
        assertThat(balance.amount()).isEqualByComparingTo("1000");
    }
}
```

---

## Quick Reference

### Commands

| Command | Description |
|---------|-------------|
| `./gradlew build` | Build the service |
| `./gradlew test` | Run unit tests |
| `./gradlew integrationTest` | Run integration tests |
| `tilt up` | Start local environment |

### Key Files

| File | Purpose |
|------|---------|
| `Account.java` | Account Aggregate (Event Sourced) |
| `Money.java` | Money Value Object |
| `EventStoreRepository.java` | PostgreSQL Event Store |
| `BalanceCacheRepository.java` | Redis Balance Cache |
| `VirtualThreadConfig.java` | Java 21 Virtual Threads |

---

## Next Steps

1. **Create account-service** - Initialize Spring Boot project
2. **Implement Value Objects** - Money, AccountId, Currency
3. **Implement Domain Events** - Account events with versioning
4. **Implement Account Aggregate** - Event sourcing logic
5. **Add Event Store** - PostgreSQL repository
6. **Add Redis Cache** - Balance caching
7. **Create REST API** - Controllers with OpenAPI docs
