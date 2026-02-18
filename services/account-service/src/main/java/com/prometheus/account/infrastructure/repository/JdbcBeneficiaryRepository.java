package com.prometheus.account.infrastructure.repository;

import com.prometheus.account.domain.model.Beneficiary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class JdbcBeneficiaryRepository implements BeneficiaryRepository {

    private final JdbcTemplate jdbc;
    private static final RowMapper<Beneficiary> ROW_MAPPER = new BeneficiaryRowMapper();

    public JdbcBeneficiaryRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Beneficiary> findById(UUID id) {
        String sql = """
                SELECT id, owner_id, name, account_number, target_account_id, beneficiary_group, verified, color, image_url, created_at, updated_at
                FROM beneficiaries WHERE id = ?
                """;
        return jdbc.query(sql, rs -> rs.next() ? Optional.of(ROW_MAPPER.mapRow(rs, 1)) : Optional.empty(), id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Beneficiary> findByOwnerId(String ownerId) {
        String sql = """
                SELECT id, owner_id, name, account_number, target_account_id, beneficiary_group, verified, color, image_url, created_at, updated_at
                FROM beneficiaries WHERE owner_id = ? ORDER BY name ASC
                """;
        return jdbc.query(sql, ROW_MAPPER, ownerId);
    }

    @Override
    @Transactional
    public Beneficiary save(Beneficiary beneficiary) {
        if (beneficiary.id() == null) {
            UUID id = UUID.randomUUID();
            Instant now = Instant.now();
            java.sql.Timestamp tsNow = java.sql.Timestamp.from(now);
            jdbc.update(
                    """
                            INSERT INTO beneficiaries (id, owner_id, name, account_number, target_account_id, beneficiary_group, verified, color, image_url, created_at, updated_at)
                            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                            """,
                    id, beneficiary.ownerId(), beneficiary.name(), beneficiary.accountNumber(),
                    beneficiary.targetAccountId(), beneficiary.beneficiaryGroup(), beneficiary.verified(),
                    beneficiary.color(), beneficiary.imageUrl(), tsNow, tsNow);
            return new Beneficiary(id, beneficiary.ownerId(), beneficiary.name(), beneficiary.accountNumber(),
                    beneficiary.targetAccountId(), beneficiary.beneficiaryGroup(), beneficiary.verified(),
                    beneficiary.color(), beneficiary.imageUrl(), now, now);
        } else {
            jdbc.update(
                    """
                            UPDATE beneficiaries SET name = ?, account_number = ?, target_account_id = ?, beneficiary_group = ?, verified = ?, color = ?, image_url = ?, updated_at = NOW()
                            WHERE id = ?
                            """,
                    beneficiary.name(), beneficiary.accountNumber(), beneficiary.targetAccountId(),
                    beneficiary.beneficiaryGroup(), beneficiary.verified(), beneficiary.color(), beneficiary.imageUrl(),
                    beneficiary.id());
            return beneficiary;
        }
    }

    @Override
    @Transactional
    public void deleteById(UUID id) {
        jdbc.update("DELETE FROM beneficiaries WHERE id = ?", id);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByOwnerIdAndTargetAccountId(String ownerId, UUID targetAccountId) {
        String sql = "SELECT COUNT(*) FROM beneficiaries WHERE owner_id = ? AND target_account_id = ?";
        Integer count = jdbc.queryForObject(sql, Integer.class, ownerId, targetAccountId);
        return count != null && count > 0;
    }

    private static class BeneficiaryRowMapper implements RowMapper<Beneficiary> {
        @Override
        public Beneficiary mapRow(ResultSet rs, int rowNum) throws SQLException {
            UUID id = rs.getObject("id") instanceof UUID u ? u : UUID.fromString(rs.getString("id"));
            UUID targetId = rs.getObject("target_account_id") instanceof UUID u ? u
                    : UUID.fromString(rs.getString("target_account_id"));
            return new Beneficiary(
                    id,
                    rs.getString("owner_id"),
                    rs.getString("name"),
                    rs.getString("account_number"),
                    targetId,
                    rs.getString("beneficiary_group"),
                    rs.getBoolean("verified"),
                    rs.getString("color"),
                    rs.getString("image_url"),
                    rs.getTimestamp("created_at").toInstant(),
                    rs.getTimestamp("updated_at").toInstant());
        }
    }
}
