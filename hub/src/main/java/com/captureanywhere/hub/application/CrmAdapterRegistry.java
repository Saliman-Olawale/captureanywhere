package com.captureanywhere.hub.application;

import com.captureanywhere.hub.domain.model.CrmType;
import com.captureanywhere.hub.domain.port.CrmPort;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Finds the adapter of a CRM, so that no use case names one (ADR-014). */
public class CrmAdapterRegistry {

    private final Map<CrmType, CrmPort> adapters = new EnumMap<>(CrmType.class);

    /** Two adapters for one CRM stop the hub. A CRM without an adapter does not. */
    public CrmAdapterRegistry(List<CrmPort> adapters) {
        for (CrmPort adapter : adapters) {
            if (this.adapters.putIfAbsent(adapter.type(), adapter) != null) {
                throw new IllegalStateException("Two adapters for " + adapter.type());
            }
        }
    }

    Optional<CrmPort> find(CrmType type) {
        return Optional.ofNullable(adapters.get(type));
    }
}
