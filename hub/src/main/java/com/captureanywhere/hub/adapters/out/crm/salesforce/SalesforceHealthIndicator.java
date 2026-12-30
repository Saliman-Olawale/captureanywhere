package com.captureanywhere.hub.adapters.out.crm.salesforce;

import com.captureanywhere.hub.domain.model.CrmConnection;
import com.captureanywhere.hub.domain.model.CrmType;
import com.captureanywhere.hub.domain.port.CrmConnectionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * Component "salesforce" of /actuator/health: DOWN when the hub cannot sign in to the Salesforce of an organisation.
 * Captures are still received. Render watches the liveness address, which ignores this component.
 */
@Component
class SalesforceHealthIndicator implements HealthIndicator {

    private static final Logger LOGGER = LoggerFactory.getLogger(SalesforceHealthIndicator.class);

    private final CrmConnectionRepository connections;
    private final SalesforceClient salesforce;

    SalesforceHealthIndicator(CrmConnectionRepository connections, SalesforceClient salesforce) {
        this.connections = connections;
        this.salesforce = salesforce;
    }

    @Override
    public Health health() {
        try {
            for (CrmConnection connection : connections.findAll(CrmType.SALESFORCE)) {
                salesforce.checkAccess(connection);
            }
            return Health.up().build();
        } catch (RuntimeException e) {
            LOGGER.warn("Salesforce is not available: {}", e.getMessage());
            return Health.down().build();
        }
    }
}
