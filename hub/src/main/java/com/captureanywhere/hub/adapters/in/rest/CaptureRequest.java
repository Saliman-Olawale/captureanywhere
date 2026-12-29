package com.captureanywhere.hub.adapters.in.rest;

import java.util.List;

/**
 * One capture as the phone sent it. Identifiers, dates and enum values stay texts: a wrong one must refuse this
 * capture only, not the whole batch.
 */
record CaptureRequest(
        String clientCaptureId,
        String type,
        String source,
        String capturedAt,
        ContactRequest contact,
        QualificationRequest qualification,
        ConsentRequest consent) {

    record ContactRequest(
            String firstName, String lastName, String company, String jobTitle, String email, String phone) {
    }

    record QualificationRequest(String rating, List<AnswerRequest> answers, String notes) {
    }

    record AnswerRequest(String question, String answer) {
    }

    record ConsentRequest(Boolean given, String textVersion, String recordedAt) {
    }
}
