package com.captureanywhere.hub.adapters.out.crm.salesforce;

import com.captureanywhere.hub.domain.model.CrmConnection;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.function.Function;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException.Unauthorized;
import org.springframework.web.client.RestClient;

/** Calls the REST API of Salesforce as the integration user of an organisation (ADR-003). */
@Component
class SalesforceClient {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);

    private final RestClient http;
    private final SalesforceTokens tokens;

    SalesforceClient() {
        this(Duration.ofSeconds(30), Duration.ofMinutes(1));
    }

    SalesforceClient(Duration readTimeout, Duration refusalKept) {
        // The JDK client follows no redirection by default: the secret never goes to another address.
        JdkClientHttpRequestFactory requests = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build());
        requests.setReadTimeout(readTimeout);
        http = RestClient.builder().requestFactory(requests).build();
        tokens = new SalesforceTokens(http, refusalKept);
    }

    /** Fails when Salesforce refuses the hub or does not answer. Sends nothing when a token is already known. */
    void checkAccess(CrmConnection connection) {
        tokens.get(connection);
    }

    /** An expired token is renewed and the request sent again, once. */
    <T> T call(CrmConnection connection, Function<RestClient, T> request) {
        String token = tokens.get(connection);
        try {
            return request.apply(signedIn(connection, token));
        } catch (Unauthorized expired) {
            try {
                return request.apply(signedIn(connection, tokens.renew(connection, token)));
            } catch (Unauthorized refused) {
                throw tokens.refuse(connection, "a new token is refused too");
            }
        }
    }

    private RestClient signedIn(CrmConnection connection, String token) {
        return http.mutate()
                .baseUrl(connection.instanceUrl())
                .defaultHeaders(headers -> headers.setBearerAuth(token))
                .build();
    }
}
