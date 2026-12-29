package com.captureanywhere.hub.adapters.in.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.captureanywhere.hub.IntegrationTest;
import com.captureanywhere.hub.TestData;
import com.captureanywhere.hub.domain.model.CaptureStatus;
import com.captureanywhere.hub.domain.model.CaptureType;
import com.captureanywhere.hub.domain.model.Event;
import com.captureanywhere.hub.domain.model.Scanner;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@IntegrationTest
@Transactional
class ExportControllerTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcClient jdbc;

    private TestData data;
    private String apiKey;
    private Event event;
    private Scanner scanner;

    @BeforeEach
    void createEvent() {
        data = new TestData(jdbc);
        UUID organisationId = data.organisation();
        apiKey = data.apiKey(organisationId);
        event = data.event(organisationId, "Roadshow Abidjan");
        scanner = data.scanner(event, "Awa");
    }

    @Test
    @DisplayName("TC-40-01, TC-40-14 the file holds the header, the leads and the check-ins")
    void exportsEveryCapture() throws Exception {
        UUID lead1 = data.capture(event, scanner, CaptureType.LEAD, CaptureStatus.IN_CRM);
        UUID lead2 = data.capture(event, scanner, CaptureType.LEAD, CaptureStatus.ERROR);
        UUID checkIn = data.capture(event, scanner, CaptureType.CHECK_IN, CaptureStatus.RECEIVED);

        assertThat(file(export(event.id(), "")).lines())
                .hasSize(4)
                .anyMatch(row -> row.startsWith(lead1 + ",LEAD,IN_CRM,"))
                .anyMatch(row -> row.startsWith(lead2 + ",LEAD,ERROR,"))
                .anyMatch(row -> row.startsWith(checkIn + ",CHECK_IN,RECEIVED,"));
    }

    @Test
    @DisplayName("TC-40-16 the answer is a CSV file to download")
    void answersWithAFile() throws Exception {
        export(event.id(), "")
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "text/csv;charset=UTF-8"))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"captures.csv\""));
    }

    @Test
    @DisplayName("the status keeps only the refused captures")
    void filtersByStatus() throws Exception {
        data.capture(event, scanner, CaptureType.LEAD, CaptureStatus.IN_CRM);
        UUID refused = data.capture(event, scanner, CaptureType.LEAD, CaptureStatus.ERROR);

        assertThat(file(export(event.id(), "?status=ERROR")).lines().skip(1))
                .singleElement().asString().startsWith(refused.toString());
    }

    @Test
    @DisplayName("TC-40-19 the separator can be a semicolon")
    void usesASemicolon() throws Exception {
        assertThat(file(export(event.id(), "?separator=SEMICOLON"))).startsWith("\uFEFFclientCaptureId;type;status;");
    }

    @Test
    @DisplayName("TC-40-13 the event of another organisation is not found, like an unknown one")
    void hidesTheEventsOfOthers() throws Exception {
        Event otherEvent = data.event(data.organisation(), "Open day Lomé");

        for (UUID eventId : new UUID[] {otherEvent.id(), UUID.randomUUID()}) {
            export(eventId, "")
                    .andExpect(status().isNotFound())
                    .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.code").value("NOT_FOUND"));
        }
    }

    @ParameterizedTest(name = "TC-40-20 {0} is refused")
    @ValueSource(strings = {"?status=DONE", "?separator=TAB"})
    void refusesAnUnknownValue(String parameters) throws Exception {
        export(event.id(), parameters)
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    @DisplayName("TC-40-17 without a key, no data")
    void refusesWithoutAKey() throws Exception {
        mvc.perform(get("/api/v1/events/{id}/captures/export", event.id())).andExpect(status().isUnauthorized());
    }

    private ResultActions export(UUID eventId, String parameters) throws Exception {
        return mvc.perform(get("/api/v1/events/" + eventId + "/captures/export" + parameters)
                .header("X-API-Key", apiKey));
    }

    private static String file(ResultActions answer) throws Exception {
        return answer.andExpect(status().isOk()).andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
    }
}
