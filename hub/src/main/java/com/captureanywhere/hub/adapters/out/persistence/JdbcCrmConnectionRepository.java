package com.captureanywhere.hub.adapters.out.persistence;

import com.captureanywhere.hub.domain.model.CrmConnection;
import com.captureanywhere.hub.domain.model.CrmType;
import com.captureanywhere.hub.domain.port.CrmConnectionRepository;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcCrmConnectionRepository implements CrmConnectionRepository {

    private final JdbcClient jdbc;
    private final SecretEncryptor encryptor;

    JdbcCrmConnectionRepository(JdbcClient jdbc, SecretEncryptor encryptor) {
        this.jdbc = jdbc;
        this.encryptor = encryptor;
    }

    @Override
    public Optional<CrmConnection> find(UUID organisationId) {
        return jdbc.sql("""
                        SELECT instance_url, client_id, secret_encrypted, key_id
                        FROM crm_connection
                        WHERE organisation_id = :organisationId
                        """)
                .param("organisationId", organisationId)
                .query((row, rowNumber) -> connection(row))
                .optional();
    }

    @Override
    public List<CrmConnection> findAll(CrmType crmType) {
        return jdbc.sql("""
                        SELECT c.instance_url, c.client_id, c.secret_encrypted, c.key_id
                        FROM crm_connection c
                        JOIN organisation o ON o.id = c.organisation_id
                        WHERE o.crm_type = :crmType
                        """)
                .param("crmType", crmType.name())
                .query((row, rowNumber) -> connection(row))
                .list();
    }

    @Override
    public void save(UUID organisationId, CrmType crmType, CrmConnection connection) {
        // One statement for both tables: both change, or neither.
        int saved = jdbc.sql("""
                        WITH connected AS (
                            UPDATE organisation SET crm_type = :crmType WHERE id = :organisationId RETURNING id
                        )
                        INSERT INTO crm_connection (id, organisation_id, instance_url, client_id, secret_encrypted, key_id)
                        SELECT gen_random_uuid(), id, :instanceUrl, :clientId, :secret, :keyId FROM connected
                        ON CONFLICT (organisation_id) DO UPDATE
                        SET instance_url = excluded.instance_url, client_id = excluded.client_id,
                            secret_encrypted = excluded.secret_encrypted, key_id = excluded.key_id
                        """)
                .param("organisationId", organisationId)
                .param("crmType", crmType.name())
                .param("instanceUrl", connection.instanceUrl())
                .param("clientId", connection.clientId())
                .param("secret", encryptor.encrypt(connection.secret()))
                .param("keyId", encryptor.keyId())
                .update();
        if (saved == 0) {
            throw new IllegalArgumentException("Unknown organisation: " + organisationId);
        }
    }

    private CrmConnection connection(ResultSet row) throws SQLException {
        return new CrmConnection(
                row.getString("instance_url"),
                row.getString("client_id"),
                encryptor.decrypt(row.getBytes("secret_encrypted"), row.getString("key_id")));
    }
}
