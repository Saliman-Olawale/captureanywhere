package com.captureanywhere.hub.config;

import com.captureanywhere.hub.application.ExportCaptures;
import com.captureanywhere.hub.application.ReadCaptureStatuses;
import com.captureanywhere.hub.application.ReceiveCaptures;
import com.captureanywhere.hub.domain.port.CaptureRepository;
import com.captureanywhere.hub.domain.port.EventRepository;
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
}
