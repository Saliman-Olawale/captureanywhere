package com.captureanywhere.hub.adapters.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import com.captureanywhere.hub.IntegrationTest;
import com.captureanywhere.hub.TestData;
import com.captureanywhere.hub.domain.model.CrmConnection;
import com.captureanywhere.hub.domain.model.CrmType;
import com.captureanywhere.hub.domain.port.CrmConnectionRepository;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@Transactional
class JdbcCrmConnectionRepositoryTests {

    private static final CrmConnection CONNECTION =
            new CrmConnection("https://northwind.my.salesforce.com", "client-id", "a-client-secret");

    @Autowired
    private CrmConnectionRepository connections;

    @Autowired
    private JdbcClient jdbc;

    private UUID organisationId;

    @BeforeEach
    void createOrganisation() {
        organisationId = new TestData(jdbc).organisation();
    }

    @Test
    @DisplayName("TC-35-14 the hub reads the connection it saved, and the secret is unreadable in the database")
    void savesAnEncryptedConnection() {
        connections.save(organisationId, CrmType.SALESFORCE, CONNECTION);

        assertThat(connections.find(organisationId)).contains(CONNECTION);
        assertThat(connections.findAll(CrmType.SALESFORCE)).containsExactly(CONNECTION);
        assertThat(connections.findAll(CrmType.HUBSPOT)).isEmpty();
        assertThat(jdbc.sql("SELECT encode(secret_encrypted, 'escape') FROM crm_connection WHERE organisation_id = ?")
                .param(organisationId).query(String.class).single()).doesNotContain("client", "secret");
    }

    @Test
    @DisplayName("a new connection replaces the previous one")
    void replacesTheConnection() {
        connections.save(organisationId, CrmType.SALESFORCE, CONNECTION);
        CrmConnection renewed = new CrmConnection(CONNECTION.instanceUrl(), CONNECTION.clientId(), "a-new-secret");

        connections.save(organisationId, CrmType.SALESFORCE, renewed);

        assertThat(connections.find(organisationId)).contains(renewed);
    }

    @Test
    @DisplayName("an organisation without a connected CRM has no connection")
    void findsNothing() {
        assertThat(connections.find(organisationId)).isEmpty();
    }

    @Test
    @DisplayName("an unknown organisation is refused")
    void refusesAnUnknownOrganisation() {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> connections.save(UUID.randomUUID(), CrmType.SALESFORCE, CONNECTION))
                .withMessageStartingWith("Unknown organisation");
    }
}
