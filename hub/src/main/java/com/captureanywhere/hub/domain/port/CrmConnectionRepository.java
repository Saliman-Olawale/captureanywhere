package com.captureanywhere.hub.domain.port;

import com.captureanywhere.hub.domain.model.CrmConnection;
import java.util.Optional;
import java.util.UUID;

/** The secret is encrypted in the storage and readable in CrmConnection (ADR-011). */
public interface CrmConnectionRepository {

    /** Empty when the organisation has no connected CRM. */
    Optional<CrmConnection> find(UUID organisationId);

    /** Replaces the previous connection: an organisation has one CRM (ADR-009). */
    void save(UUID organisationId, CrmConnection connection);
}
