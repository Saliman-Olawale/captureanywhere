package com.captureanywhere.hub.config;

import com.captureanywhere.hub.adapters.in.rest.ApiKeyFilter;
import com.captureanywhere.hub.adapters.in.rest.SignedInScanner;
import com.captureanywhere.hub.application.FindOrganisationByApiKey;
import com.captureanywhere.hub.domain.port.ApiKeyRepository;
import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;

/**
 * Every address is closed, except the ones listed here (ADR-008).
 * Two separate doors: a scanner only opens the captures, an API key opens everything but the captures.
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnWebApplication
class SecurityConfiguration {

    private static final String UNAUTHORIZED = """
            {"title":"Authentication required","status":401,"code":"UNAUTHORIZED"}""";

    /** Without the test scanner of DevelopmentConfiguration, nobody can sign in here before CA-19. */
    @Bean
    @Order(1)
    SecurityFilterChain scannerSecurity(HttpSecurity http, ObjectProvider<SignedInScanner> testScanner) {
        testScanner.ifAvailable(scanner -> http.anonymous(anonymous -> anonymous
                .principal(scanner)
                .authorities(SignedInScanner.AUTHORITY)));
        return withoutSession(http)
                .securityMatcher("/api/v1/captures/**")
                .authorizeHttpRequests(requests -> requests.anyRequest().hasAuthority(SignedInScanner.AUTHORITY))
                .build();
    }

    @Bean
    SecurityFilterChain security(
            HttpSecurity http,
            ApiKeyRepository apiKeys,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver errors) {
        return withoutSession(http)
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers("/actuator/health/**").permitAll()
                        // API documentation: open until the first real organisation (CA-93).
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui.html", "/swagger-ui/**").permitAll()
                        // Second pass of a request that already failed: keep its real error instead of a 401.
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .anyRequest().authenticated())
                .addFilterBefore(
                        new ApiKeyFilter(new FindOrganisationByApiKey(apiKeys), errors),
                        AnonymousAuthenticationFilter.class)
                .build();
    }

    /** The key or the token travels in a header, so there is no session and no cookie to protect against CSRF. */
    private static HttpSecurity withoutSession(HttpSecurity http) {
        return http
                .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(unauthorized()))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(AbstractHttpConfigurer::disable);
    }

    private static AuthenticationEntryPoint unauthorized() {
        return (request, response, exception) -> {
            response.setStatus(401);
            response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
            response.getOutputStream().print(UNAUTHORIZED);
        };
    }
}
