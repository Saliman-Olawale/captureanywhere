package com.captureanywhere.hub.adapters.out.crm.salesforce;

import com.captureanywhere.hub.domain.model.CrmConnection;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.MediaType;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/**
 * Access tokens of the hub, one per connection, with the OAuth 2.0 client credentials flow (ADR-003).
 * Salesforce does not say when a token expires: it is kept until Salesforce refuses it.
 */
class SalesforceTokens {

    /** Either a token, or the reason of a refusal and the time of the next attempt. */
    private record Access(String token, String refusal, Instant nextAttempt) {
    }

    private record TokenAnswer(@JsonProperty("access_token") String accessToken) {
    }

    private record ErrorAnswer(String error, @JsonProperty("error_description") String description) {
    }

    private final RestClient http;
    private final Duration refusalKept;
    private final Map<CrmConnection, Access> accesses = new ConcurrentHashMap<>();

    /** A refusal is kept for a while too: a wrong secret must not send one request per capture. */
    SalesforceTokens(RestClient http, Duration refusalKept) {
        this.http = http;
        this.refusalKept = refusalKept;
    }

    String get(CrmConnection connection) {
        Access access = accesses.get(connection);
        if (access == null || (access.token() == null && !Instant.now().isBefore(access.nextAttempt()))) {
            access = request(connection);
            accesses.put(connection, access);
        }
        if (access.token() == null) {
            throw new SalesforceAccessDeniedException(access.refusal());
        }
        return access.token();
    }

    /** Another call may have renewed the token already: only the refused one is forgotten. */
    String renew(CrmConnection connection, String refusedToken) {
        accesses.computeIfPresent(connection, (key, access) -> refusedToken.equals(access.token()) ? null : access);
        return get(connection);
    }

    SalesforceAccessDeniedException refuse(CrmConnection connection, String reason) {
        accesses.put(connection, refusal(reason));
        return new SalesforceAccessDeniedException(reason);
    }

    /** A timeout or a 5xx is not a refusal: the exception goes to the caller, which tries again later. */
    private Access request(CrmConnection connection) {
        String form = "grant_type=client_credentials"
                + "&client_id=" + encode(connection.clientId())
                + "&client_secret=" + encode(connection.secret());
        try {
            TokenAnswer answer = http.post()
                    .uri(connection.instanceUrl() + "/services/oauth2/token")
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    // As bytes: at the DEBUG level, Spring writes the body of a request in the logs.
                    .body(form.getBytes(StandardCharsets.UTF_8))
                    .retrieve()
                    .body(TokenAnswer.class);
            return answer == null || answer.accessToken() == null
                    ? refusal("no token in the answer")
                    : new Access(answer.accessToken(), null, null);
        } catch (HttpClientErrorException e) {
            return refusal(reason(e));
        }
    }

    private Access refusal(String reason) {
        return new Access(null, reason, Instant.now().plus(refusalKept));
    }

    /** For example "invalid_grant (no client credentials user enabled)". */
    private static String reason(HttpClientErrorException e) {
        try {
            ErrorAnswer answer = e.getResponseBodyAs(ErrorAnswer.class);
            return answer.error() + " (" + answer.description() + ")";
        } catch (RuntimeException notJson) {
            return "HTTP " + e.getStatusCode().value();
        }
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
