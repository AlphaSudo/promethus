package com.prometheus.account.infrastructure.repository;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prometheus.account.domain.model.AccountId;
import com.prometheus.account.domain.model.Money;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import java.time.Duration;
import java.util.Optional;

/**
 * Redis implementation of Balance Cache.
 * 
 * Provides sub-millisecond balance lookups by caching
 * the computed balance after event replay.
 * 
 * Cache invalidation happens on every balance-changing operation.
 */
@Repository
public class RedisBalanceCacheRepository implements BalanceCacheRepository {
    
    private static final Logger log = LoggerFactory.getLogger(RedisBalanceCacheRepository.class);
    
    private static final String KEY_PREFIX = "account:balance:";
    private static final Duration CACHE_TTL = Duration.ofMinutes(30);
    
    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;
    
    public RedisBalanceCacheRepository(StringRedisTemplate redis, ObjectMapper objectMapper) {
        this.redis = redis;
        this.objectMapper = objectMapper;
    }
    
    @Override
    public void cache(AccountId accountId, Money balance) {
        String key = buildKey(accountId);
        try {
            String value = objectMapper.writeValueAsString(new CachedBalance(
                balance.amount().toPlainString(),
                balance.currency().name()
            ));
            redis.opsForValue().set(key, value, CACHE_TTL);
            log.debug("Cached balance for account {}: {}", accountId, balance.toFormattedString());
        } catch (JsonProcessingException e) {
            log.warn("Failed to cache balance for account {}", accountId, e);
        }
    }
    
    @Override
    public Optional<Money> getBalance(AccountId accountId) {
        String key = buildKey(accountId);
        String value = redis.opsForValue().get(key);
        
        if (value == null) {
            log.debug("Cache miss for account {}", accountId);
            return Optional.empty();
        }
        
        try {
            CachedBalance cached = objectMapper.readValue(value, CachedBalance.class);
            Money balance = Money.of(
                cached.amount(),
                com.prometheus.account.domain.model.Currency.valueOf(cached.currency())
            );
            log.debug("Cache hit for account {}: {}", accountId, balance.toFormattedString());
            return Optional.of(balance);
        } catch (JsonProcessingException e) {
            log.warn("Failed to deserialize cached balance for account {}", accountId, e);
            invalidate(accountId);
            return Optional.empty();
        }
    }
    
    @Override
    public void invalidate(AccountId accountId) {
        String key = buildKey(accountId);
        Boolean deleted = redis.delete(key);
        if (Boolean.TRUE.equals(deleted)) {
            log.debug("Invalidated cache for account {}", accountId);
        }
    }
    
    @Override
    public boolean isCached(AccountId accountId) {
        String key = buildKey(accountId);
        Boolean exists = redis.hasKey(key);
        return Boolean.TRUE.equals(exists);
    }
    
    private String buildKey(AccountId accountId) {
        return KEY_PREFIX + accountId.value().toString();
    }
    
    /**
     * Internal record for JSON serialization.
     */
    private record CachedBalance(String amount, String currency) {}
}
