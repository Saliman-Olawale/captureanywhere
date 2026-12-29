package com.captureanywhere.hub.adapters.out.persistence;

import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import com.captureanywhere.hub.domain.model.Event;
import com.captureanywhere.hub.domain.port.EventRepository;

@Repository
class JdbcEventRepository implements EventRepository {
    private final JdbcClient jdbc;

    JdbcEventRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Event> find(UUID eventId, UUID organisationId) {
        return jdbc.sql("""
                        SELECT id, name
                        FROM event
                        WHERE id = :eventId AND organisation_id = :organisationId
                        """)
                .param("eventId", eventId)
                .param("organisationId", organisationId)
                .query((row, rowNumber) -> new Event(row.getObject("id", UUID.class), row.getString("name")))
                .optional();
    }
}
