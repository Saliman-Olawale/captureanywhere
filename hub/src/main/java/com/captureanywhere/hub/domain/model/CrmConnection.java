package com.captureanywhere.hub.domain.model;

/** How the hub signs in to the CRM of one organisation. The secret is already decrypted. */
public record CrmConnection(String instanceUrl, String clientId, String secret) {

    /** The secret never reaches a log or an error message. */
    @Override
    public String toString() {
        return "CrmConnection[hidden]";
    }
}
