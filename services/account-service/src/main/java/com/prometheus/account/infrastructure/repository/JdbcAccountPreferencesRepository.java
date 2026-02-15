package com.prometheus.account.infrastructure.repository;

import com.prometheus.account.domain.model.AccountId;
import com.prometheus.account.domain.model.AccountPreferences;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class JdbcAccountPreferencesRepository implements AccountPreferencesRepository {

    private final JdbcTemplate jdbc;

    public JdbcAccountPreferencesRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AccountPreferences> findByAccountId(AccountId accountId) {
        String sql = """
                SELECT account_id, owner_id, nickname, color_hex, is_primary, daily_limit, monthly_limit
                FROM account_preferences WHERE account_id = ?
                """;
        return jdbc.query(sql, rs -> {
            if (rs.next()) {
                return Optional.of(mapRow(rs));
            }
            return Optional.empty();
        }, accountId.value());
    }

    @Override
    @Transactional(readOnly = true)
    public List<AccountPreferences> findByOwnerId(String ownerId) {
        String sql = """
                SELECT account_id, owner_id, nickname, color_hex, is_primary, daily_limit, monthly_limit
                FROM account_preferences WHERE owner_id = ? ORDER BY is_primary DESC, created_at ASC
                """;
        return jdbc.query(sql, (rs, rowNum) -> mapRow(rs), ownerId);
    }

    @Override
    @Transactional
    public void insert(AccountPreferences preferences) {
        jdbc.update("""
                INSERT INTO account_preferences (account_id, owner_id, nickname, color_hex, is_primary, daily_limit, monthly_limit)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """,
                preferences.accountId(),
                preferences.ownerId(),
                preferences.nickname(),
                preferences.colorHex(),
                preferences.isPrimary(),
                preferences.dailyLimit(),
                preferences.monthlyLimit());
    }

    @Override
    @Transactional
    public void update(AccountPreferences preferences) {
        jdbc.update("""
                UPDATE account_preferences
                SET nickname = ?, color_hex = ?, is_primary = ?, daily_limit = ?, monthly_limit = ?, updated_at = NOW()
                WHERE account_id = ?
                """,
                preferences.nickname(),
                preferences.colorHex(),
                preferences.isPrimary(),
                preferences.dailyLimit(),
                preferences.monthlyLimit(),
                preferences.accountId());
    }

    @Override
    @Transactional
    public void setPrimaryAccount(AccountId accountId, String ownerId) {
        jdbc.update("UPDATE account_preferences SET is_primary = false, updated_at = NOW() WHERE owner_id = ?", ownerId);
        jdbc.update("UPDATE account_preferences SET is_primary = true, updated_at = NOW() WHERE account_id = ? AND owner_id = ?",
                accountId.value(), ownerId);
    }

    private static AccountPreferences mapRow(java.sql.ResultSet rs) throws java.sql.SQLException {
        Object accountIdObj = rs.getObject("account_id");
        UUID accountId = accountIdObj instanceof UUID u ? u : UUID.fromString(accountIdObj.toString());
        return new AccountPreferences(
                accountId,
                rs.getString("owner_id"),
                rs.getString("nickname"),
                rs.getString("color_hex"),
                rs.getBoolean("is_primary"),
                rs.getBigDecimal("daily_limit"),
                rs.getBigDecimal("monthly_limit"));
    }
}
