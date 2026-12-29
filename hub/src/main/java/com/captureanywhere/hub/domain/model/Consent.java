package com.captureanywhere.hub.domain.model;

import java.time.Instant;

public record Consent(boolean given, String textVersion, Instant recordedAt) {
}
