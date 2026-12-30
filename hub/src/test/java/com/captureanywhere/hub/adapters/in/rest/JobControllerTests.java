package com.captureanywhere.hub.adapters.in.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.captureanywhere.hub.IntegrationTest;
import com.captureanywhere.hub.TestData;
import com.captureanywhere.hub.adapters.in.schedule.DeliveryWorker;
import com.captureanywhere.hub.application.DeliverCaptures;
import com.captureanywhere.hub.domain.model.CaptureStatus;
import com.captureanywhere.hub.domain.model.CaptureType;
import com.captureanywhere.hub.domain.model.CrmType;
import com.captureanywhere.hub.domain.model.Event;
import com.captureanywhere.hub.domain.model.Scanner;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
@ExtendWith(OutputCaptureExtension.class)
class JobControllerTests {

    private static final String JOBS = "/internal/jobs/run";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private DeliveryWorker deliveryWorker;

    @Autowired
    private DeliverCaptures deliverCaptures;

    @Autowired
    private JdbcClient jdbc;

    @Test
    @DisplayName("TC-37-20 with the token, the capture that is due is sent and the other one waits")
    void sendsWhatIsDue() throws Exception {
        jdbc.sql("DELETE FROM outbox").update();
        TestData data = new TestData(jdbc);
        Event event = data.event(data.organisation(CrmType.CSV), "Roadshow Abidjan");
        Scanner scanner = data.scanner(event, "Awa");
        UUID due = waiting(data, event, scanner, 0);
        UUID later = waiting(data, event, scanner, 30);
        doAnswer(call -> deliverCaptures.deliverDue()).when(deliveryWorker).wakeUp();

        mvc.perform(post(JOBS).header("Authorization", "Bearer test-jobs-token")).andExpect(status().isAccepted());

        assertThat(syncStatus(due)).isEqualTo("READY_TO_EXPORT");
        assertThat(syncStatus(later)).isEqualTo("RECEIVED");
    }

    @Test
    @DisplayName("TC-37-21 without the right token nothing is sent, and the token is never logged")
    void refusesAnotherToken(CapturedOutput logs) throws Exception {
        mvc.perform(post(JOBS))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
        mvc.perform(post(JOBS).header("Authorization", "Bearer wrong-token")).andExpect(status().isUnauthorized());

        verifyNoInteractions(deliveryWorker);
        assertThat(logs).doesNotContain("wrong-token");
    }

    private UUID waiting(TestData data, Event event, Scanner scanner, int minutes) {
        UUID id = data.capture(event, scanner, CaptureType.LEAD, CaptureStatus.RECEIVED);
        jdbc.sql("""
                        INSERT INTO outbox (id, capture_id, attempts, next_attempt_at)
                        SELECT gen_random_uuid(), id, 1, now() + make_interval(mins => ?)
                        FROM capture WHERE client_capture_id = ?
                        """)
                .params(minutes, id)
                .update();
        return id;
    }

    private String syncStatus(UUID id) {
        return jdbc.sql("SELECT sync_status FROM capture WHERE client_capture_id = ?")
                .param(id).query(String.class).single();
    }
}
