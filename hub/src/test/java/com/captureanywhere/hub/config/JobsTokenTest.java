package com.captureanywhere.hub.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class JobsTokenTest {

    @ParameterizedTest(name = "header [{0}], token [{1}]: {2}")
    @DisplayName("TC-37-21 only the exact token opens the jobs, and nothing does when the hub has no token")
    @CsvSource(nullValues = "none", value = {
        "Bearer abc, abc, true",
        "Bearer abcd, abc, false",
        "abc, abc, false",
        "none, abc, false",
        "'Bearer ', '', false",
        "none, '', false"
    })
    void comparesTheToken(String header, String token, boolean opens) {
        assertThat(SecurityConfiguration.isJobsToken(header, token)).isEqualTo(opens);
    }
}
