package com.captureanywhere.hub.domain.model;

/** The values are the ones of the API contract. */
public enum FieldErrorCode {
    REQUIRED,
    TOO_LONG,
    INVALID_FORMAT,
    INVALID_VALUE,
    DUPLICATE_IN_BATCH,
    ID_NOT_AVAILABLE,
    REFUSED_BY_CRM
}
