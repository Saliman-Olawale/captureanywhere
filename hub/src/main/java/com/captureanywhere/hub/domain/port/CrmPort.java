package com.captureanywhere.hub.domain.port;

import com.captureanywhere.hub.domain.model.Capture;
import com.captureanywhere.hub.domain.model.CrmConnection;
import com.captureanywhere.hub.domain.model.CrmType;
import com.captureanywhere.hub.domain.model.DeliveryResult;
import java.util.List;

/** One implementation per CRM (ADR-014). */
public interface CrmPort {

    CrmType type();

    /**
     * Returns exactly one result per capture. A problem with the CRM is a result, never an exception.
     * The connection is null for an organisation without a connected CRM.
     */
    List<DeliveryResult> deliver(CrmConnection connection, List<Capture> captures);
}
