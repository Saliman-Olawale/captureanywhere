package com.captureanywhere.hub.adapters.in.rest;

import com.captureanywhere.hub.adapters.in.rest.CaptureRequest.AnswerRequest;
import com.captureanywhere.hub.adapters.in.rest.CaptureRequest.ConsentRequest;
import com.captureanywhere.hub.adapters.in.rest.CaptureRequest.ContactRequest;
import com.captureanywhere.hub.adapters.in.rest.CaptureRequest.QualificationRequest;
import com.captureanywhere.hub.domain.model.Answer;
import com.captureanywhere.hub.domain.model.Capture;
import com.captureanywhere.hub.domain.model.CaptureSource;
import com.captureanywhere.hub.domain.model.CaptureStatus;
import com.captureanywhere.hub.domain.model.CaptureType;
import com.captureanywhere.hub.domain.model.Consent;
import com.captureanywhere.hub.domain.model.Contact;
import com.captureanywhere.hub.domain.model.Event;
import com.captureanywhere.hub.domain.model.FieldError;
import com.captureanywhere.hub.domain.model.FieldErrorCode;
import com.captureanywhere.hub.domain.model.Qualification;
import com.captureanywhere.hub.domain.model.Rating;
import com.captureanywhere.hub.domain.model.Scanner;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Turns one capture of the request into a Capture of the domain, with the rules of the API contract.
 * Finds every problem at once, so that a person corrects them in one go.
 */
final class CaptureReader {

    /** The id is null when it was missing or malformed. The capture is null when there is an error. */
    record Result(UUID clientCaptureId, Capture capture, List<FieldError> errors) {
    }

    private static final int MAX_ANSWERS = 20;
    private static final int NO_LIMIT = Integer.MAX_VALUE;

    /** UUID.fromString alone also accepts "1-1-1-1-1". */
    private static final Pattern UUID_FORMAT = Pattern.compile("[0-9a-fA-F]{8}(-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}");

    /** Something, an @, then a domain with an extension. The CRM has the last word. */
    private static final Pattern EMAIL_FORMAT = Pattern.compile("[^\\s@]+@[^\\s@.]+(\\.[^\\s@.]+)+");

    private final List<FieldError> errors = new ArrayList<>();

    private CaptureReader() {
    }

    static Result read(CaptureRequest request, Event event, Scanner scanner) {
        return new CaptureReader().capture(request, event, scanner);
    }

    private Result capture(CaptureRequest request, Event event, Scanner scanner) {
        if (request == null) {
            refuse("clientCaptureId", FieldErrorCode.REQUIRED);
            return new Result(null, null, errors);
        }
        UUID id = id("clientCaptureId", request.clientCaptureId());
        CaptureType type = choice("type", required("type", request.type(), NO_LIMIT), CaptureType.class);
        CaptureSource source = choice("source", required("source", request.source(), NO_LIMIT), CaptureSource.class);
        Instant capturedAt = date("capturedAt", request.capturedAt());
        Contact contact = contact(request.contact());
        // The contract ignores the qualification of a check-in.
        Qualification qualification = type == CaptureType.CHECK_IN ? null : qualification(request.qualification());
        Consent consent = consent(request.consent(), type);

        Capture capture = errors.isEmpty()
                ? new Capture(id, event, scanner, type, source, capturedAt, contact, qualification, consent,
                        CaptureStatus.RECEIVED)
                : null;
        return new Result(id, capture, errors);
    }

    private Contact contact(ContactRequest contact) {
        if (contact == null) {
            refuse("contact", FieldErrorCode.REQUIRED);
            return null;
        }
        return new Contact(
                required("contact.firstName", contact.firstName(), 40),
                required("contact.lastName", contact.lastName(), 80),
                optional("contact.company", contact.company(), 255),
                optional("contact.jobTitle", contact.jobTitle(), 128),
                email("contact.email", contact.email()),
                optional("contact.phone", contact.phone(), 40));
    }

    private Qualification qualification(QualificationRequest qualification) {
        if (qualification == null) {
            return null;
        }
        return new Qualification(
                choice("qualification.rating", clean(qualification.rating()), Rating.class),
                answers(qualification.answers()),
                optional("qualification.notes", qualification.notes(), 5000));
    }

    private List<Answer> answers(List<AnswerRequest> requests) {
        if (requests == null) {
            return List.of();
        }
        if (requests.size() > MAX_ANSWERS) {
            refuse("qualification.answers", FieldErrorCode.TOO_LONG);
            return List.of();
        }
        List<Answer> answers = new ArrayList<>();
        for (int i = 0; i < requests.size(); i++) {
            AnswerRequest request = requests.get(i);
            String path = "qualification.answers[" + i + "]";
            answers.add(new Answer(
                    required(path + ".question", request == null ? null : request.question(), 80),
                    required(path + ".answer", request == null ? null : request.answer(), 255)));
        }
        return answers;
    }

    private Consent consent(ConsentRequest consent, CaptureType type) {
        if (consent == null) {
            if (type == CaptureType.LEAD) {
                refuse("consent", FieldErrorCode.REQUIRED);
            }
            return null;
        }
        if (consent.given() == null) {
            refuse("consent.given", FieldErrorCode.REQUIRED);
        }
        return new Consent(
                Boolean.TRUE.equals(consent.given()),
                required("consent.textVersion", consent.textVersion(), 40),
                date("consent.recordedAt", consent.recordedAt()));
    }

    private String required(String field, String value, int maxLength) {
        if (clean(value) == null) {
            refuse(field, FieldErrorCode.REQUIRED);
        }
        return optional(field, value, maxLength);
    }

    /** The length is checked without the spaces at both ends. */
    private String optional(String field, String value, int maxLength) {
        String text = clean(value);
        if (text != null && text.length() > maxLength) {
            refuse(field, FieldErrorCode.TOO_LONG);
            return null;
        }
        return text;
    }

    /** An empty text becomes null. PostgreSQL refuses the character NUL in a jsonb column. */
    private static String clean(String value) {
        String text = value == null ? "" : value.replace("\0", "").strip();
        return text.isEmpty() ? null : text;
    }

    private String email(String field, String value) {
        String email = required(field, value, 80);
        if (email == null) {
            return null;
        }
        if (!EMAIL_FORMAT.matcher(email).matches()) {
            refuse(field, FieldErrorCode.INVALID_FORMAT);
        }
        return email.toLowerCase(Locale.ROOT);
    }

    private UUID id(String field, String value) {
        String id = required(field, value, NO_LIMIT);
        if (id == null) {
            return null;
        }
        if (!UUID_FORMAT.matcher(id).matches()) {
            refuse(field, FieldErrorCode.INVALID_FORMAT);
            return null;
        }
        return UUID.fromString(id);
    }

    /** Milliseconds, like the clock of the phone: PostgreSQL would round a finer value, and a resend would differ. */
    private Instant date(String field, String value) {
        String date = required(field, value, NO_LIMIT);
        if (date == null) {
            return null;
        }
        try {
            OffsetDateTime parsed = OffsetDateTime.parse(date);
            if (parsed.getYear() >= 0 && parsed.getYear() <= 9999) {
                return parsed.toInstant().truncatedTo(ChronoUnit.MILLIS);
            }
        } catch (DateTimeParseException e) {
            // Same answer as a year out of range.
        }
        refuse(field, FieldErrorCode.INVALID_FORMAT);
        return null;
    }

    private <E extends Enum<E>> E choice(String field, String value, Class<E> type) {
        if (value == null) {
            return null;
        }
        for (E constant : type.getEnumConstants()) {
            if (constant.name().equals(value)) {
                return constant;
            }
        }
        refuse(field, FieldErrorCode.INVALID_VALUE);
        return null;
    }

    private void refuse(String field, FieldErrorCode code) {
        errors.add(new FieldError(field, code));
    }
}
