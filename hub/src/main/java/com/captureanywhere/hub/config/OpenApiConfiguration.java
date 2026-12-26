package com.captureanywhere.hub.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class OpenApiConfiguration {

    @Bean
    OpenAPI hubOpenApi() {
        return new OpenAPI().info(new Info()
                .title("CaptureAnywhere Capture Hub API")
                .version("1.0.0")
                .description("Reference contract: docs/api/openapi-v1.yaml"));
    }
}