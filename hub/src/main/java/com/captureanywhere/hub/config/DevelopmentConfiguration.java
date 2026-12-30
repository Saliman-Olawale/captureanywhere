package com.captureanywhere.hub.config;

import com.captureanywhere.hub.adapters.in.rest.SignedInScanner;
import com.captureanywhere.hub.domain.model.Event;
import com.captureanywhere.hub.domain.model.Scanner;
import java.util.UUID;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * On a developer's computer only: until the sign-in of the scanners exists (CA-19), every phone is this test scanner.
 * Never set the profile "dev" on a server: its API would accept captures from anyone.
 */
@Configuration(proxyBeanMethods = false)
@Profile("dev")
class DevelopmentConfiguration {

    /** The same id for the organisation, the event and the scanner: easy to recognise in the database. */
    private static final UUID ID = UUID.fromString("00000000-0000-4000-8000-000000000001");

    @Bean
    SignedInScanner testScanner(JdbcClient jdbc) {
        Event event = new Event(ID, "Test event");
        Scanner scanner = new Scanner(ID, "Test scanner");
        jdbc.sql("""
                        INSERT INTO organisation (id, name, crm_type) VALUES (:id, 'Test organisation', 'CSV')
                        ON CONFLICT DO NOTHING
                        """)
                .param("id", ID)
                .update();
        jdbc.sql("""
                        INSERT INTO event (id, organisation_id, name, starts_on, ends_on, time_zone,
                                           invitation_hash, invitation_encrypted)
                        VALUES (:id, :id, :name, '2027-01-01', '2027-12-31', 'UTC', 'none', '')
                        ON CONFLICT DO NOTHING
                        """)
                .param("id", ID)
                .param("name", event.name())
                .update();
        jdbc.sql("""
                        INSERT INTO scanner_device (id, event_id, display_name, device_id) VALUES (:id, :id, :name, :id)
                        ON CONFLICT DO NOTHING
                        """)
                .param("id", ID)
                .param("name", scanner.name())
                .update();
        return new SignedInScanner(event, scanner);
    }
}
