package com.captureanywhere.hub.adapters.in.rest;

import com.captureanywhere.hub.application.ExportCaptures;
import com.captureanywhere.hub.domain.model.Capture;
import com.captureanywhere.hub.domain.model.CaptureStatus;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
class ExportController {

    private final ExportCaptures exportCaptures;

    ExportController(ExportCaptures exportCaptures) {
        this.exportCaptures = exportCaptures;
    }

    /** The organisation comes from the API key, never from the address. */
    @GetMapping(path = "/api/v1/events/{eventId}/captures/export", produces = "text/csv;charset=UTF-8")
    ResponseEntity<byte[]> export(
            @AuthenticationPrincipal UUID organisationId,
            @PathVariable UUID eventId,
            @RequestParam(required = false) CaptureStatus status,
            @RequestParam(defaultValue = "COMMA") CsvSeparator separator) {
        List<Capture> captures = exportCaptures.export(organisationId, eventId, status)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"captures.csv\"")
                .body(CapturesCsv.of(captures, separator));
    }
}
