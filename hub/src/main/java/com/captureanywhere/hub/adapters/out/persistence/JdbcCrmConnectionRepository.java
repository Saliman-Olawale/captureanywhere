package com.captureanywhere.hub.adapters.out.persistence;

import com.captureanywhere.hub.domain.model.CrmConnection;
import com.captureanywhere.hub.domain.port.CrmConnectionRepository;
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
                .query((row, rowNumber) -> new CrmConnection(
                        row.getString("instance_url"),
                        row.getString("client_id"),
                        encryptor.decrypt(row.getBytes("secret_encrypted"), row.getString("key_id"))))
                .optional();
    }

    @Override
    public void save(UUID organisationId, CrmConnection connection) {
        jdbc.sql("""
                        INSERT INTO crm_connection (id, organisation_id, instance_url, client_id, secret_encrypted, key_id)
                        VALUES (gen_random_uuid(), :organisationId, :instanceUrl, :clientId, :secret, :keyId)
                        ON CONFLICT (organisation_id) DO UPDATE
                        SET instance_url = excluded.instance_url, client_id = excluded.client_id,
                            secret_encrypted = excluded.secret_encrypted, key_id = excluded.key_id
                        """)
                .param("organisationId", organisationId)
                .param("instanceUrl", connection.instanceUrl())
                .param("clientId", connection.clientId())
                .param("secret", encryptor.encrypt(connection.secret()))
                .param("keyId", encryptor.keyId())
                .update();
    }
}
