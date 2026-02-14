package com.prometheus.account.infrastructure.repository;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.prometheus.account.domain.event.*;
import com.prometheus.account.domain.exception.AccountNotFoundException;
import com.prometheus.account.domain.model.Account;
import com.prometheus.account.domain.model.AccountId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ConcurrentModificationException;
import java.util.List;

/**
 * PostgreSQL implementation of the Event Store.
 * 
 * Uses JDBC for simple, efficient event storage with:
 * - Optimistic concurrency control (unique constraint on aggregate_id +
 * version)
 * - JSON serialization for event data
 * - Efficient querying by aggregate ID
 */
@Repository
public class JdbcEventStoreRepository implements EventStoreRepository {

    private static final Logger log = LoggerFactory.getLogger(JdbcEventStoreRepository.class);

    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper;

    public JdbcEventStoreRepository(JdbcTemplate jdbc, ObjectMapper objectMapper) {
        this.jdbc = jdbc;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public void save(Account account) {
        var events = account.getUncommittedEvents();
        if (events.isEmpty()) {
            log.debug("No uncommitted events to save for account {}", account.getId());
            return;
        }

        log.debug("Saving {} events for account {}", events.size(), account.getId());

        long currentVersion = account.getVersion() - events.size();

        for (DomainEvent event : events) {
            currentVersion++;
            try {
                insertEvent(event, currentVersion);
            } catch (DuplicateKeyException e) {
                throw new ConcurrentModificationException(
                        "Account " + account.getId() + " was modified by another transaction");
            }
        }

        account.clearUncommittedEvents();
        log.info("Saved {} events for account {}, new version: {}",
                events.size(), account.getId(), account.getVersion());
    }

    private void insertEvent(DomainEvent event, long sequenceVersion) {
        String sql = """
                INSERT INTO events
                (event_id, aggregate_id, aggregate_type, event_type, event_data, version, occurred_at)
                VALUES (?, ?, ?, ?, ?::jsonb, ?, ?)
                """;

        try {
            String eventData = objectMapper.writeValueAsString(event);

            jdbc.update(sql,
                    event.eventId(),
                    event.aggregateId(),
                    "Account",
                    event.eventType(),
                    eventData,
                    sequenceVersion,
                    Timestamp.from(event.occurredAt()));
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize event: " + event.eventType(), e);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Account load(AccountId accountId) {
        List<DomainEvent> events = loadAllEvents(accountId);

        if (events.isEmpty()) {
            throw new AccountNotFoundException(accountId);
        }

        return Account.reconstitute(events);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean exists(AccountId accountId) {
        String sql = "SELECT COUNT(*) FROM events WHERE aggregate_id = ? AND aggregate_type = 'Account'";
        Integer count = jdbc.queryForObject(sql, Integer.class, accountId.value());
        return count != null && count > 0;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DomainEvent> loadEventsUntil(AccountId accountId, Instant until) {
        String sql = """
                SELECT event_id, aggregate_id, event_type, event_data, version, occurred_at
                FROM events
                WHERE aggregate_id = ? AND aggregate_type = 'Account' AND occurred_at <= ?
                ORDER BY version ASC
                """;

        return jdbc.query(sql, new EventRowMapper(), accountId.value(), Timestamp.from(until));
    }

    @Override
    @Transactional(readOnly = true)
    public long getCurrentVersion(AccountId accountId) {
        String sql = """
                SELECT COALESCE(MAX(version), 0)
                FROM events
                WHERE aggregate_id = ? AND aggregate_type = 'Account'
                """;

        Long version = jdbc.queryForObject(sql, Long.class, accountId.value());
        return version != null ? version : 0;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DomainEvent> loadAllEvents(AccountId accountId) {
        String sql = """
                SELECT event_id, aggregate_id, event_type, event_data, version, occurred_at
                FROM events
                WHERE aggregate_id = ? AND aggregate_type = 'Account'
                ORDER BY version ASC
                """;

        return jdbc.query(sql, new EventRowMapper(), accountId.value());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<DomainEvent> loadEventsPaginated(AccountId accountId, Pageable pageable) {
        // Count total events for this account
        String countSql = """
                SELECT COUNT(*) FROM events
                WHERE aggregate_id = ? AND aggregate_type = 'Account'
                """;
        Long totalEvents = jdbc.queryForObject(countSql, Long.class, accountId.value());
        long total = totalEvents != null ? totalEvents : 0;

        // Load page of events (newest first for transaction history)
        String sql = """
                SELECT event_id, aggregate_id, event_type, event_data, version, occurred_at
                FROM events
                WHERE aggregate_id = ? AND aggregate_type = 'Account'
                ORDER BY version DESC
                LIMIT ? OFFSET ?
                """;

        List<DomainEvent> events = jdbc.query(
                sql, new EventRowMapper(),
                accountId.value(),
                pageable.getPageSize(),
                pageable.getOffset());

        return new PageImpl<>(events, pageable, total);
    }

    @Override
    @Transactional(readOnly = true)
    public String findAccountIdByOwnerId(String ownerId) {
        String sql = """
                SELECT aggregate_id FROM events
                WHERE aggregate_type = 'Account'
                AND event_type = 'AccountCreatedEvent'
                AND event_data->>'ownerId' = ?
                ORDER BY occurred_at ASC
                LIMIT 1
                """;

        List<String> results = jdbc.queryForList(sql, String.class, ownerId);
        return results.isEmpty() ? null : results.get(0);
    }

    /**
     * RowMapper for deserializing events from the database.
     */
    private class EventRowMapper implements RowMapper<DomainEvent> {
        @Override
        public DomainEvent mapRow(ResultSet rs, int rowNum) throws SQLException {
            String eventType = rs.getString("event_type");
            String eventData = rs.getString("event_data");

            try {
                return switch (eventType) {
                    case "AccountCreatedEvent" ->
                        objectMapper.readValue(eventData, AccountCreatedEvent.class);
                    case "MoneyDepositedEvent" ->
                        objectMapper.readValue(eventData, MoneyDepositedEvent.class);
                    case "MoneyWithdrawnEvent" ->
                        objectMapper.readValue(eventData, MoneyWithdrawnEvent.class);
                    case "AccountClosedEvent" ->
                        objectMapper.readValue(eventData, AccountClosedEvent.class);
                    default ->
                        throw new IllegalArgumentException("Unknown event type: " + eventType);
                };
            } catch (JsonProcessingException e) {
                throw new SQLException("Failed to deserialize event: " + eventType, e);
            }
        }
    }
}
