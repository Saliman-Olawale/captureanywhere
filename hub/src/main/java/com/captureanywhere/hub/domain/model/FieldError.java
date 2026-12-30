package com.captureanywhere.hub.domain.model;

/** The field is a path such as "contact.email". Never holds the value, which can be personal data. */
public record FieldError(String field, FieldErrorCode code) {
}
