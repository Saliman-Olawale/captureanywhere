package com.captureanywhere.hub.domain.model;

import java.util.List;

/** Rating and notes are null when the scanner left them out. */
public record Qualification(Rating rating, List<Answer> answers, String notes) {

    public static final Qualification NONE = new Qualification(null, List.of(), null);

    public Qualification {
        answers = answers == null ? List.of() : List.copyOf(answers);
    }

    /** Notes are free text: they can hold personal data. */
    @Override
    public String toString() {
        return "Qualification[hidden]";
    }
}
