package com.captureanywhere.hub.adapters.out.crm.csv;

import com.captureanywhere.hub.domain.model.Capture;
import com.captureanywhere.hub.domain.model.CrmConnection;
import com.captureanywhere.hub.domain.model.CrmType;
import com.captureanywhere.hub.domain.model.DeliveryResult;
import com.captureanywhere.hub.domain.model.DeliveryResult.ReadyToExport;
import com.captureanywhere.hub.domain.port.CrmPort;
import java.util.List;
import org.springframework.stereotype.Component;

/** Sends nothing: the use case ExportCaptures writes the file when the organisation asks for it. */
@Component
class CsvCrmAdapter implements CrmPort {

    @Override
    public CrmType type() {
        return CrmType.CSV;
    }

    @Override
    public List<DeliveryResult> deliver(CrmConnection connection, List<Capture> captures) {
        return captures.stream()
                .<DeliveryResult>map(capture -> new ReadyToExport(capture.clientCaptureId()))
                .toList();
    }
}
