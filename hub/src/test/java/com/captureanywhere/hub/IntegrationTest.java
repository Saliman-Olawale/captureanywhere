package com.captureanywhere.hub;

import com.captureanywhere.hub.adapters.in.schedule.DeliveryWorker;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * The whole hub with a real PostgreSQL. Every class that uses it shares the same hub and the same database.
 * The delivery worker does nothing here: a test that needs a delivery starts it itself.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest(properties = {
        "captureanywhere.encryption-key=dGVzdC1rZXktb25seS1uZXZlci11c2UtaXQtb25saW4=",
        "captureanywhere.jobs-token=test-jobs-token",
        "captureanywhere.scan-app-addresses=https://captureanywhere-scan.team.workers.dev,"
                + "https://*-captureanywhere-scan.team.workers.dev"})
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@MockitoBean(types = DeliveryWorker.class)
public @interface IntegrationTest {
}
