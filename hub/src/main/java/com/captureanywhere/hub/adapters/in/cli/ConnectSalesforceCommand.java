package com.captureanywhere.hub.adapters.in.cli;

import com.captureanywhere.hub.domain.model.CrmConnection;
import com.captureanywhere.hub.domain.model.CrmType;
import com.captureanywhere.hub.domain.port.CrmConnectionRepository;
import java.io.Console;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Connects an organisation to its Salesforce. The secret is typed here, so it is in no file and in no history. */
@Component
@Profile("connect-salesforce")
class ConnectSalesforceCommand implements ApplicationRunner {

    private static final Pattern MY_DOMAIN = Pattern.compile("https://[a-z0-9.-]+\\.my\\.salesforce\\.com");

    private final CrmConnectionRepository connections;
    private final HealthIndicator salesforce;

    ConnectSalesforceCommand(
            CrmConnectionRepository connections,
            @Qualifier("salesforceHealthIndicator") HealthIndicator salesforce) {
        this.connections = connections;
        this.salesforce = salesforce;
    }

    @Override
    public void run(ApplicationArguments arguments) {
        Console console = System.console();
        try {
            connect(console);
        } catch (IllegalArgumentException | IllegalStateException e) {
            console.printf("Not connected: %s%n", e.getMessage());
        }
    }

    private void connect(Console console) {
        UUID organisationId = UUID.fromString(console.readLine("Organisation id: ").strip());
        String instanceUrl = instanceUrl(console.readLine("My Domain (https://....my.salesforce.com): "));
        String clientId = console.readLine("Consumer Key: ").strip();
        String secret = new String(console.readPassword("Consumer Secret (not displayed): ")).strip();
        // Nothing is visible while typing: the length shows a paste that failed.
        console.printf("%d characters received%n", secret.length());

        connections.save(organisationId, CrmType.SALESFORCE, new CrmConnection(instanceUrl, clientId, secret));
        console.printf("Saved, encrypted. Salesforce: %s%n", salesforce.health().getStatus());
    }

    /** The other addresses of an org, such as lightning.force.com, give no token. */
    static String instanceUrl(String typed) {
        String url = typed.strip().replaceAll("/+$", "");
        if (!MY_DOMAIN.matcher(url).matches()) {
            throw new IllegalArgumentException("Copy the address of Setup > My Domain, with https:// in front");
        }
        return url;
    }
}
