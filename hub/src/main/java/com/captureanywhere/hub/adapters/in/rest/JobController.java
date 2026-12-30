package com.captureanywhere.hub.adapters.in.rest;

import com.captureanywhere.hub.adapters.in.schedule.DeliveryWorker;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Called every hour by GitHub Actions, because the hub sleeps on Render free (ADR-015). Not part of the API. */
@Hidden
@RestController
class JobController {

    private final DeliveryWorker deliveryWorker;

    JobController(DeliveryWorker deliveryWorker) {
        this.deliveryWorker = deliveryWorker;
    }

    @PostMapping("/internal/jobs/run")
    @ResponseStatus(HttpStatus.ACCEPTED)
    void run() {
        deliveryWorker.wakeUp();
    }
}
