package com.captureanywhere.hub.adapters.in.rest;

import com.captureanywhere.hub.domain.model.Event;
import com.captureanywhere.hub.domain.model.Scanner;

/** The phone that calls the API, and the only event it can work for. */
public record SignedInScanner(Event event, Scanner scanner) {

    public static final String AUTHORITY = "SCANNER";
}
