package com.captureanywhere.hub.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.captureanywhere.hub.IntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Before a call, the browser asks the hub whether the page may make it (CORS).
 * The accepted addresses are in {@link IntegrationTest}.
 */
@IntegrationTest
class ScanAppAddressesTests {

    private static final String CAPTURES = "/api/v1/captures";

    @Autowired
    private MockMvc mvc;

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {
            "https://captureanywhere-scan.team.workers.dev",
            "https://ca-22-scan-captureanywhere-scan.team.workers.dev"})
    @DisplayName("TC-86-06, TC-86-07 the scan app and its previews may call the hub")
    void acceptsTheScanApp(String address) throws Exception {
        mvc.perform(browserQuestion(CAPTURES, address))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, address));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {
            "https://example.com",
            "null",
            "http://captureanywhere-scan.team.workers.dev",
            "https://captureanywhere-scan.other.workers.dev",
            "https://ca-22-captureanywhere-scan.other.workers.dev",
            "https://captureanywhere-scan.team.workers.dev.example.com"})
    @DisplayName("TC-86-06, TC-86-07 any other website is refused")
    void refusesOtherWebsites(String address) throws Exception {
        mvc.perform(browserQuestion(CAPTURES, address))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    @Test
    @DisplayName("TC-86-06 the scan app opens its own addresses only, not the export")
    void keepsTheExportClosed() throws Exception {
        String export = "/api/v1/events/3f0c1b8e-6a56-4a55-9a0e-0c3d5a1f7b21/captures/export";

        mvc.perform(browserQuestion(export, "https://captureanywhere-scan.team.workers.dev"))
                .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    @Test
    @DisplayName("TC-86-06 being accepted here does not replace the token, and the app can read the refusal")
    void stillAsksForAToken() throws Exception {
        String scanApp = "https://captureanywhere-scan.team.workers.dev";

        mvc.perform(post(CAPTURES).header(HttpHeaders.ORIGIN, scanApp))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, scanApp))
                .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS));
    }

    @Test
    @DisplayName("TC-86-06 the real call of another website is refused too")
    void refusesTheCallItself() throws Exception {
        mvc.perform(post(CAPTURES).header(HttpHeaders.ORIGIN, "https://example.com"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("TC-86-06 a tool that is not a web page only needs its token")
    void ignoresToolsWithoutAnOrigin() throws Exception {
        mvc.perform(post(CAPTURES)).andExpect(status().isUnauthorized());
    }

    private static MockHttpServletRequestBuilder browserQuestion(String path, String address) {
        return options(path)
                .header(HttpHeaders.ORIGIN, address)
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "authorization,content-type");
    }
}
