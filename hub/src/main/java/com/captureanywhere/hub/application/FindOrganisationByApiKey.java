package com.captureanywhere.hub.application;

import com.captureanywhere.hub.domain.port.ApiKeyRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

/** Finds who calls the API. The database only knows the SHA-256 hash of a key (ADR-011). */
public class FindOrganisationByApiKey {

    private final ApiKeyRepository apiKeys;

    public FindOrganisationByApiKey(ApiKeyRepository apiKeys) {
        this.apiKeys = apiKeys;
    }

    public Optional<UUID> find(String apiKey) {
        return apiKeys.findOrganisationId(sha256(apiKey));
    }

    private static String sha256(String value) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Every Java platform provides SHA-256", e);
        }
    }
}
