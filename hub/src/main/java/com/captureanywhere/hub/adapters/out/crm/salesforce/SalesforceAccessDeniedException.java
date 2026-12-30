package com.captureanywhere.hub.adapters.out.crm.salesforce;

/**
 * Salesforce answers, but refuses the hub: wrong secret, app revoked, missing user. Trying again does not help, an
 * administrator has to act. The message never holds a secret.
 */
class SalesforceAccessDeniedException extends RuntimeException {

    SalesforceAccessDeniedException(String reason) {
        super("Salesforce refuses the hub: " + reason);
    }
}
