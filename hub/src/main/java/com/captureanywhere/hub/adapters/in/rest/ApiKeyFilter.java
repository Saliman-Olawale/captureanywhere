package com.captureanywhere.hub.adapters.in.rest;

import com.captureanywhere.hub.application.FindOrganisationByApiKey;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.UUID;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Signs in the organisation that owns the key of the X-API-Key header (ADR-008).
 * It refuses nothing itself: without a valid key the caller stays anonymous, and the security rules answer 401.
 */
public class ApiKeyFilter extends OncePerRequestFilter {

    private static final String HEADER = "X-API-Key";

    private final FindOrganisationByApiKey organisations;

    public ApiKeyFilter(FindOrganisationByApiKey organisations) {
        this.organisations = organisations;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String apiKey = request.getHeader(HEADER);
        if (apiKey != null) {
            organisations.find(apiKey).ifPresent(ApiKeyFilter::signIn);
        }
        chain.doFilter(request, response);
    }

    /** Controllers read the organisation with @AuthenticationPrincipal UUID. */
    private static void signIn(UUID organisationId) {
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(organisationId, null, List.of()));
        SecurityContextHolder.setContext(context);
    }
}
