package com.prometheus.account.domain.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for AccountId value object.
 */
class AccountIdTest {

    @Nested
    @DisplayName("Generation")
    class Generation {

        @Test
        @DisplayName("should generate unique account IDs")
        void shouldGenerateUniqueAccountIds() {
            AccountId id1 = AccountId.generate();
            AccountId id2 = AccountId.generate();

            assertThat(id1).isNotNull();
            assertThat(id2).isNotNull();
            assertThat(id1).isNotEqualTo(id2);
        }

        @Test
        @DisplayName("should generate valid UUID value")
        void shouldGenerateValidUuidValue() {
            AccountId id = AccountId.generate();

            assertThat(id.value()).isNotNull();
            assertThat(id.value()).isInstanceOf(UUID.class);
        }
    }

    @Nested
    @DisplayName("From String")
    class FromString {

        @Test
        @DisplayName("should create from valid UUID string")
        void shouldCreateFromValidUuidString() {
            UUID expected = UUID.randomUUID();
            AccountId id = AccountId.from(expected.toString());

            assertThat(id.value()).isEqualTo(expected);
        }

        @Test
        @DisplayName("should reject null string")
        void shouldRejectNullString() {
            assertThatThrownBy(() -> AccountId.from(null))
                    .isInstanceOf(NullPointerException.class);
        }

        @Test
        @DisplayName("should reject invalid UUID format")
        void shouldRejectInvalidUuidFormat() {
            assertThatThrownBy(() -> AccountId.from("not-a-valid-uuid"))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("should reject empty string")
        void shouldRejectEmptyString() {
            assertThatThrownBy(() -> AccountId.from(""))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    @DisplayName("Constructor")
    class Constructor {

        @Test
        @DisplayName("should reject null UUID value")
        void shouldRejectNullUuidValue() {
            assertThatThrownBy(() -> new AccountId(null))
                    .isInstanceOf(NullPointerException.class)
                    .hasMessageContaining("Account ID cannot be null");
        }
    }

    @Nested
    @DisplayName("Equality")
    class Equality {

        @Test
        @DisplayName("should be equal for same UUID")
        void shouldBeEqualForSameUuid() {
            UUID uuid = UUID.randomUUID();
            AccountId id1 = new AccountId(uuid);
            AccountId id2 = new AccountId(uuid);

            assertThat(id1).isEqualTo(id2);
            assertThat(id1.hashCode()).isEqualTo(id2.hashCode());
        }

        @Test
        @DisplayName("should not be equal for different UUIDs")
        void shouldNotBeEqualForDifferentUuids() {
            AccountId id1 = AccountId.generate();
            AccountId id2 = AccountId.generate();

            assertThat(id1).isNotEqualTo(id2);
        }
    }

    @Nested
    @DisplayName("ToString")
    class ToStringTests {

        @Test
        @DisplayName("should return UUID string representation")
        void shouldReturnUuidStringRepresentation() {
            UUID uuid = UUID.randomUUID();
            AccountId id = new AccountId(uuid);

            assertThat(id.toString()).isEqualTo(uuid.toString());
        }
    }
}
