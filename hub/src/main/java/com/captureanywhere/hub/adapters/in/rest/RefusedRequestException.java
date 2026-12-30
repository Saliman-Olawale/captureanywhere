package com.captureanywhere.hub.adapters.in.rest;

import org.springframework.http.HttpStatus;

/** The whole request is refused, with a code of the API contract. */
class RefusedRequestException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    RefusedRequestException(HttpStatus status, String title, String code) {
        super(title);
        this.status = status;
        this.code = code;
    }

    HttpStatus status() {
        return status;
    }

    String code() {
        return code;
    }
}
