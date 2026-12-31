package com.captureanywhere.hub.adapters.out.crm.salesforce;

import static com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder.okForJson;
import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.any;
import static com.github.tomakehurst.wiremock.client.WireMock.anyUrl;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.patch;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.serverError;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;

import com.captureanywhere.hub.adapters.out.crm.CrmPortContractTest;
import com.captureanywhere.hub.domain.model.CrmConnection;
import com.captureanywhere.hub.domain.port.CrmPort;
import com.github.tomakehurst.wiremock.extension.ResponseDefinitionTransformerV2;
import com.github.tomakehurst.wiremock.http.ResponseDefinition;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import com.github.tomakehurst.wiremock.stubbing.ServeEvent;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.RegisterExtension;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

class SalesforceContractTest extends CrmPortContractTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    @RegisterExtension
    static final WireMockExtension WIREMOCK = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort().extensions(new Upsert()))
            .build();

    @BeforeEach
    void startSalesforce() {
        WIREMOCK.stubFor(post("/services/oauth2/token").willReturn(okJson("{\"access_token\": \"a-token\"}")));
        WIREMOCK.stubFor(patch("/services/data/v68.0/composite/sobjects/Lead_Capture__c/Client_Capture_Id__c")
                .willReturn(aResponse().withTransformers(Upsert.NAME)));
    }

    @Override
    protected CrmPort adapter() {
        return new SalesforceCrmAdapter(new SalesforceClient(Duration.ofSeconds(5), Duration.ofMinutes(1)), JSON);
    }

    @Override
    protected CrmConnection connection() {
        return new CrmConnection(WIREMOCK.baseUrl(), "client-id", "secret");
    }

    @Override
    protected void stopTheCrm() {
        WIREMOCK.stubFor(any(anyUrl()).willReturn(serverError()));
    }

    /** Like Salesforce: 200 records at most, answers in the order of the request, one record per External ID. */
    private static class Upsert implements ResponseDefinitionTransformerV2 {

        private static final String NAME = "upsert";

        @Override
        public ResponseDefinition transform(ServeEvent call) {
            JsonNode records = JSON.readTree(call.getRequest().getBodyAsString()).get("records");
            if (records.size() > 200) {
                return aResponse().withStatus(400).build();
            }
            return okForJson(records.valueStream().map(Upsert::answer).toList()).build();
        }

        private static Map<String, Object> answer(JsonNode record) {
            return record.get("Email__c").asString().equals(REFUSED_EMAIL)
                    ? Map.of("success", false, "errors", List.of(Map.of("statusCode", "INVALID_EMAIL_ADDRESS",
                            "message", "a message", "fields", List.of("Email__c"))))
                    : Map.of("success", true, "errors", List.of(),
                            "id", "record of " + record.get("Client_Capture_Id__c").asString());
        }

        @Override
        public boolean applyGlobally() {
            return false;
        }

        @Override
        public String getName() {
            return NAME;
        }
    }
}
