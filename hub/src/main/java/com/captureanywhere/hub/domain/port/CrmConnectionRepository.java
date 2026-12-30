package com.captureanywhere.hub.domain.port;

import com.captureanywhere.hub.domain.model.CrmConnection;
import com.captureanywhere.hub.domain.model.CrmType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** The secret is encrypted in the storage and readable in CrmConnection (ADR-011). */
public interface CrmConnectionRepository {

    /** Empty when the organisation has no connected CRM. */
    Optional<CrmConnection> find(UUID organisationId);

    List<CrmConnection> findAll(CrmType crmType);

    /** Replaces the previous connection and CRM of the organisation: it has only one (ADR-009). */
    void save(UUID organisationId, CrmType crmType, CrmConnection connection);
}
