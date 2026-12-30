package com.captureanywhere.hub.config;

import com.captureanywhere.hub.application.CrmAdapterRegistry;
import com.captureanywhere.hub.application.DeliverCaptures;
import com.captureanywhere.hub.application.ExportCaptures;
import com.captureanywhere.hub.application.ReadCaptureStatuses;
import com.captureanywhere.hub.application.ReceiveCaptures;
import com.captureanywhere.hub.domain.port.CaptureRepository;
import com.captureanywhere.hub.domain.port.CrmConnectionRepository;
import com.captureanywhere.hub.domain.port.CrmPort;
import com.captureanywhere.hub.domain.port.EventRepository;
import com.captureanywhere.hub.domain.port.OutboxRepository;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** The use cases do not know Spring (ADR-014), so they are created here. */
@Configuration(proxyBeanMethods = false)
class UseCaseConfiguration {

    @Bean
    ExportCaptures exportCaptures(EventRepository events, CaptureRepository captures) {
        return new ExportCaptures(events, captures);
    }

    @Bean
    ReceiveCaptures receiveCaptures(CaptureRepository captures) {
        return new ReceiveCaptures(captures);
    }

    @Bean
    ReadCaptureStatuses readCaptureStatuses(CaptureRepository captures) {
        return new ReadCaptureStatuses(captures);
    }

    @Bean
    DeliverCaptures deliverCaptures(
            OutboxRepository outbox, CrmConnectionRepository connections, List<CrmPort> crmAdapters) {
        return new DeliverCaptures(outbox, connections, new CrmAdapterRegistry(crmAdapters));
    }
}
