package com.captureanywhere.hub.domain.model;

/** Company, job title and phone are null when unknown. */
public record Contact(
        String firstName,
        String lastName,
        String company,
        String jobTitle,
        String email,
        String phone) {

    /** Personal data never reaches a log or an error message. */
    @Override
    public String toString() {
        return "Contact[hidden]";
    }
}
