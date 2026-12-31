package com.captureanywhere.hub.adapters.out.crm.salesforce;

import com.captureanywhere.hub.domain.model.Capture;
import com.captureanywhere.hub.domain.model.CrmConnection;
import com.captureanywhere.hub.domain.model.CrmType;
import com.captureanywhere.hub.domain.model.DeliveryResult;
import com.captureanywhere.hub.domain.model.DeliveryResult.Delivered;
import com.captureanywhere.hub.domain.model.DeliveryResult.Rejected;
import com.captureanywhere.hub.domain.model.DeliveryResult.Retry;
import com.captureanywhere.hub.domain.model.ErrorReason;
import com.captureanywhere.hub.domain.model.FieldError;
import com.captureanywhere.hub.domain.model.FieldErrorCode;
import com.captureanywhere.hub.domain.port.CrmPort;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.IntStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.json.JsonMapper;

/** Writes the captures in Lead_Capture__c, and nothing else: a Flow and Apex do the rest (ADR-016). */
@Component
class SalesforceCrmAdapter implements CrmPort {

    private static final Logger LOGGER = LoggerFactory.getLogger(SalesforceCrmAdapter.class);

    /** Upsert: creates the record, or updates the one that has the same External ID (ADR-004). */
    private static final String UPSERT = "/services/data/v68.0/composite/sobjects/"
            + LeadCaptureRecord.OBJECT + "/" + LeadCaptureRecord.EXTERNAL_ID;

    /** Limit of Salesforce for one request. */
    private static final int MAX_RECORDS = 200;

    /** A person can correct these. Any other error waits: the data is good, something else has to change. */
    private static final Set<String> DATA_ERRORS = Set.of(
            "FIELD_CUSTOM_VALIDATION_EXCEPTION",
            "FIELD_INTEGRITY_EXCEPTION",
            "INVALID_EMAIL_ADDRESS",
            "INVALID_OR_NULL_FOR_RESTRICTED_PICKLIST",
            "REQUIRED_FIELD_MISSING",
            "STRING_TOO_LONG");

    private record UpsertResult(String id, boolean success, List<RecordError> errors) {
    }

    private record RecordError(String statusCode, String message, List<String> fields) {
    }

    private final SalesforceClient salesforce;
    private final JsonMapper json;

    SalesforceCrmAdapter(SalesforceClient salesforce, JsonMapper json) {
        this.salesforce = salesforce;
        this.json = json;
    }

    @Override
    public CrmType type() {
        return CrmType.SALESFORCE;
    }

    @Override
    public List<DeliveryResult> deliver(CrmConnection connection, List<Capture> captures) {
        if (connection == null) {
            return retry(captures, "Salesforce is not connected", true);
        }
        List<DeliveryResult> results = new ArrayList<>();
        for (int start = 0; start < captures.size(); start += MAX_RECORDS) {
            List<Capture> batch = captures.subList(start, Math.min(start + MAX_RECORDS, captures.size()));
            try {
                results.addAll(upsert(connection, batch));
            } catch (RestClientException | SalesforceAccessDeniedException e) {
                // The other batches would fail too: they wait without a request.
                LOGGER.warn("Salesforce did not take the captures: {}", e instanceof SalesforceAccessDeniedException
                        ? e.getMessage()
                        : e.getClass().getSimpleName());
                results.addAll(retry(captures.subList(start, captures.size()), e.getMessage(), isAccessRefused(e)));
                break;
            }
        }
        return results;
    }

    /** Salesforce answers in the order of the request. */
    private List<DeliveryResult> upsert(CrmConnection connection, List<Capture> batch) {
        // As bytes: at the DEBUG level, Spring writes the body of a request in the logs.
        byte[] body = json.writeValueAsBytes(Map.of(
                "allOrNone", false,
                "records", batch.stream().map(LeadCaptureRecord::of).toList()));
        UpsertResult[] answers = salesforce.call(connection, api -> api.patch()
                .uri(UPSERT)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(UpsertResult[].class));
        if (answers == null || answers.length != batch.size()) {
            throw new RestClientException("Salesforce did not answer for each capture");
        }
        return IntStream.range(0, answers.length).mapToObj(i -> result(batch.get(i), answers[i])).toList();
    }

    private static DeliveryResult result(Capture capture, UpsertResult answer) {
        if (answer.success()) {
            return new Delivered(capture.clientCaptureId(), answer.id());
        }
        RecordError error = answer.errors().getFirst();
        // The message can quote the contact: it stays in the database.
        LOGGER.warn("Salesforce refuses the capture {}: {}", capture.clientCaptureId(), error.statusCode());
        String message = error.statusCode() + ": " + error.message();
        return DATA_ERRORS.contains(error.statusCode())
                ? new Rejected(capture.clientCaptureId(), ErrorReason.INVALID_DATA, message, fields(answer.errors()))
                : new Retry(capture.clientCaptureId(), message, isAccessRefused(error.statusCode()));
    }

    private static List<FieldError> fields(List<RecordError> errors) {
        return errors.stream()
                .flatMap(error -> error.fields().stream())
                .map(LeadCaptureRecord::contractName)
                .filter(Objects::nonNull)
                .distinct()
                .map(field -> new FieldError(field, FieldErrorCode.REFUSED_BY_CRM))
                .toList();
    }

    /** A right is missing in the permission set of the integration user, or a trigger fails: both need a person. */
    private static boolean isAccessRefused(String statusCode) {
        return statusCode.startsWith("INSUFFICIENT_ACCESS")
                || statusCode.startsWith("INVALID_FIELD")
                || statusCode.equals("INVALID_TYPE")
                || statusCode.equals("CANNOT_INSERT_UPDATE_ACTIVATE_ENTITY");
    }

    /** A 4xx needs an administrator, except the daily limit of requests, which ends by itself. */
    private static boolean isAccessRefused(RuntimeException e) {
        return e instanceof SalesforceAccessDeniedException
                || e instanceof HttpClientErrorException http
                && !http.getResponseBodyAsString().contains("REQUEST_LIMIT_EXCEEDED");
    }

    private static List<DeliveryResult> retry(List<Capture> captures, String message, boolean accessRefused) {
        return captures.stream()
                .<DeliveryResult>map(capture -> new Retry(capture.clientCaptureId(), message, accessRefused))
                .toList();
    }
}
