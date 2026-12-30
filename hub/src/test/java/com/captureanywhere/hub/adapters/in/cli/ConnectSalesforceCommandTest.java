package com.captureanywhere.hub.adapters.in.cli;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ConnectSalesforceCommandTest {

    @ParameterizedTest(name = "TC-35-16 {0} is accepted")
    @ValueSource(strings = {
        "https://northwind.my.salesforce.com",
        " https://northwind.my.salesforce.com/ ",
        "https://northwind-dev-ed.develop.my.salesforce.com"
    })
    void acceptsMyDomain(String typed) {
        assertThat(ConnectSalesforceCommand.instanceUrl(typed)).startsWith("https://").endsWith(".my.salesforce.com");
    }

    @ParameterizedTest(name = "TC-35-16 {0} is refused")
    @ValueSource(strings = {
        "http://northwind.my.salesforce.com",
        "northwind.my.salesforce.com",
        "https://northwind.lightning.force.com",
        "https://login.salesforce.com",
        "https://northwind.my.salesforce.com.example.com",
        "https://example.com/northwind.my.salesforce.com"
    })
    void refusesOtherAddresses(String typed) {
        assertThatIllegalArgumentException().isThrownBy(() -> ConnectSalesforceCommand.instanceUrl(typed));
    }
}
