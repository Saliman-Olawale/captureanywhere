package com.captureanywhere.hub.domain.port;

import java.util.Optional;
import java.util.UUID;

public interface ApiKeyRepository {

    /** Organisation that owns the key. Empty when the key is unknown or revoked. */
    Optional<UUID> findOrganisationId(String keyHash);
}
