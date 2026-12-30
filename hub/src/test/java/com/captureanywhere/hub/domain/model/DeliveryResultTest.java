package com.captureanywhere.hub.domain.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class DeliveryResultTest {

    @Test
    @DisplayName("the message of the CRM and the secret are never printed")
    void hidesSensitiveValues() {
        UUID id = UUID.randomUUID();
        String message = "Invalid email: jane.doe@example.com";

        assertThat(new DeliveryResult.Rejected(id, ErrorReason.INVALID_DATA, message, List.of()).toString())
                .contains(id.toString(), "INVALID_DATA")
                .doesNotContain("jane.doe");
        assertThat(new DeliveryResult.Retry(id, message, false).toString()).doesNotContain("jane.doe");
        assertThat(new CrmConnection("https://crm.example.com", "client", "s3cret").toString())
                .doesNotContain("s3cret");
    }
}
