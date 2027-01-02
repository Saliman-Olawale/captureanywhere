package com.captureanywhere.hub.config;

import com.captureanywhere.hub.adapters.in.rest.ApiKeyFilter;
import com.captureanywhere.hub.adapters.in.rest.SignedInScanner;
import com.captureanywhere.hub.application.FindOrganisationByApiKey;
import com.captureanywhere.hub.domain.port.ApiKeyRepository;
import jakarta.servlet.DispatcherType;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.servlet.HandlerExceptionResolver;

/**
 * Every address is closed, except the ones listed here (ADR-008).
 * Three separate doors: a scanner only opens the captures, the token of GitHub Actions only opens the jobs,
 * and an API key opens the rest.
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
    @Order(2)
    SecurityFilterChain jobSecurity(HttpSecurity http, @Value("${captureanywhere.jobs-token}") String token) {
        return withoutSession(http)
                .securityMatcher("/internal/**")
                .authorizeHttpRequests(requests -> requests.anyRequest().access((caller, call) ->
                        new AuthorizationDecision(
                                isJobsToken(call.getRequest().getHeader(HttpHeaders.AUTHORIZATION), token))))
                .build();
    }

    /** Without a token in the configuration, nobody can start the jobs. */
    static boolean isJobsToken(String header, String token) {
        // Always takes the same time, so that the duration of the answer says nothing about the token.
        return header != null && !token.isEmpty() && MessageDigest.isEqual(
                header.getBytes(StandardCharsets.UTF_8), ("Bearer " + token).getBytes(StandardCharsets.UTF_8));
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

    /**
     * The only websites whose pages may call the hub: the scan app and its previews (CA-86).
     * Bruno and the CRMs are not web pages: this rule does not concern them.
     */
    @Bean
    CorsConfigurationSource corsConfigurationSource(
            @Value("${captureanywhere.scan-app-addresses}") List<String> addresses) {
        var scanApp = new CorsConfiguration();
        scanApp.setAllowedOriginPatterns(addresses);
        scanApp.setAllowedMethods(List.of("GET", "POST"));
        scanApp.setAllowedHeaders(List.of(HttpHeaders.AUTHORIZATION, HttpHeaders.CONTENT_TYPE));
        // The browser remembers the answer for one hour instead of asking before each call.
        scanApp.setMaxAge(Duration.ofHours(1));

        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/v1/captures/**", scanApp);
        source.registerCorsConfiguration("/api/v1/scanners/**", scanApp);
        return source;
    }

    /** The key or the token travels in a header, so there is no session and no cookie to protect against CSRF. */
    private static HttpSecurity withoutSession(HttpSecurity http) {
        return http
                .cors(Customizer.withDefaults())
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
