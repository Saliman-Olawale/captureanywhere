package com.captureanywhere.hub.adapters.in.rest;

import com.captureanywhere.hub.adapters.in.schedule.DeliveryWorker;
import com.captureanywhere.hub.application.ReadCaptureStatuses;
import com.captureanywhere.hub.application.ReceiveCaptures;
import com.captureanywhere.hub.domain.model.Capture;
import com.captureanywhere.hub.domain.model.SyncResult;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The event comes from the sign-in of the scanner, never from the request. */
@RestController
@RequestMapping("/api/v1/captures")
class CaptureController {

    record CaptureBatch(List<CaptureRequest> captures) {
    }

    record SyncResultList(List<CaptureResult> results) {
    }

    record StatusRequest(List<UUID> clientCaptureIds) {
    }

    record CaptureStatusList(List<CaptureResult> captures) {
    }

    private static final Logger LOGGER = LoggerFactory.getLogger(CaptureController.class);
    private static final int MAX_ITEMS = 200;

    private final ReceiveCaptures receiveCaptures;
    private final ReadCaptureStatuses readCaptureStatuses;
    private final DeliveryWorker deliveryWorker;

    CaptureController(
            ReceiveCaptures receiveCaptures, ReadCaptureStatuses readCaptureStatuses, DeliveryWorker deliveryWorker) {
        this.receiveCaptures = receiveCaptures;
        this.readCaptureStatuses = readCaptureStatuses;
        this.deliveryWorker = deliveryWorker;
    }

    @PostMapping
    SyncResultList send(@AuthenticationPrincipal SignedInScanner caller, @RequestBody CaptureBatch batch) {
        checkSize(batch.captures());
        List<CaptureReader.Result> read = batch.captures().stream()
                .map(request -> CaptureReader.read(request, caller.event(), caller.scanner()))
                .toList();
        List<Capture> valid = read.stream().map(CaptureReader.Result::capture).filter(Objects::nonNull).toList();
        Iterator<SyncResult> received = receiveCaptures.receive(valid).iterator();
        deliveryWorker.wakeUp();

        List<CaptureResult> results = new ArrayList<>();
        for (CaptureReader.Result capture : read) {
            if (capture.capture() != null) {
                results.add(CaptureResult.of(results.size(), received.next()));
            } else {
                // The errors name the fields, never their values.
                LOGGER.warn("Capture {} refused: {}", capture.clientCaptureId(), capture.errors());
                results.add(CaptureResult.of(
                        results.size(), SyncResult.invalid(capture.clientCaptureId(), capture.errors())));
            }
        }
        return new SyncResultList(results);
    }

    @PostMapping("/statuses")
    CaptureStatusList statuses(@AuthenticationPrincipal SignedInScanner caller, @RequestBody StatusRequest request) {
        checkSize(request.clientCaptureIds());
        return new CaptureStatusList(readCaptureStatuses.read(caller.event(), request.clientCaptureIds()).stream()
                .map(result -> CaptureResult.of(null, result))
                .toList());
    }

    private static void checkSize(List<?> items) {
        if (items == null || items.isEmpty()) {
            throw new RefusedRequestException(HttpStatus.BAD_REQUEST, "The batch is empty", "EMPTY_BATCH");
        }
        if (items.size() > MAX_ITEMS) {
            throw new RefusedRequestException(
                    HttpStatus.CONTENT_TOO_LARGE, "The batch has more than 200 items", "BATCH_TOO_LARGE");
        }
    }
}
