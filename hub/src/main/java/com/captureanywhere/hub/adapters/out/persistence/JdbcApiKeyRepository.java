package com.captureanywhere.hub.adapters.out.persistence;

import com.captureanywhere.hub.domain.port.ApiKeyRepository;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcApiKeyRepository implements ApiKeyRepository {

    private final JdbcClient jdbc;

    JdbcApiKeyRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<UUID> findOrganisationId(String keyHash) {
        return jdbc.sql("""
                        SELECT organisation_id
                        FROM api_key
                        WHERE key_hash = :keyHash AND revoked_at IS NULL
                        """)
                .param("keyHash", keyHash)
                .query(UUID.class)
                .optional();
    }
}
