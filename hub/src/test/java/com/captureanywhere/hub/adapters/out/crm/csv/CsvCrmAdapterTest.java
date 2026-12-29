package com.captureanywhere.hub.adapters.out.crm.csv;

import static org.assertj.core.api.Assertions.assertThat;

import com.captureanywhere.hub.domain.model.Capture;
import com.captureanywhere.hub.domain.model.CaptureSource;
import com.captureanywhere.hub.domain.model.CaptureStatus;
import com.captureanywhere.hub.domain.model.CaptureType;
import com.captureanywhere.hub.domain.model.Contact;
import com.captureanywhere.hub.domain.model.CrmType;
import com.captureanywhere.hub.domain.model.DeliveryResult.ReadyToExport;
import com.captureanywhere.hub.domain.model.Event;
import com.captureanywhere.hub.domain.model.Scanner;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CsvCrmAdapterTest {

    private final CsvCrmAdapter adapter = new CsvCrmAdapter();

    @Test
    @DisplayName("each capture gets its own READY_TO_EXPORT result, without a connection")
    void answersReadyToExportForEachCapture() {
        Capture first = checkIn();
        Capture second = checkIn();

        assertThat(adapter.deliver(null, List.of(first, second))).containsExactly(
                new ReadyToExport(first.clientCaptureId()),
                new ReadyToExport(second.clientCaptureId()));
    }

    @Test
    @DisplayName("it serves the organisations of type CSV")
    void servesCsvOrganisations() {
        assertThat(adapter.type()).isEqualTo(CrmType.CSV);
    }

    private static Capture checkIn() {
        return new Capture(
                UUID.randomUUID(),
                new Event(UUID.randomUUID(), "Roadshow Abidjan"),
                new Scanner(UUID.randomUUID(), "Awa"),
                CaptureType.CHECK_IN,
                CaptureSource.QR_VCARD,
                Instant.parse("2027-01-20T10:30:00Z"),
                new Contact("Jane", "Doe", null, null, "jane.doe@example.com", null),
                null,
                null,
                CaptureStatus.RECEIVED);
    }
}
