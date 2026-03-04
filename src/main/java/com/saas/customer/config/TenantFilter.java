package com.saas.customer.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Lit les headers X-Tenant-ID et X-User-ID injectés par la gateway
 * et les stocke dans le TenantContext pour la durée de la requête.
 *
 * La validation JWT a déjà été faite par la gateway — ce service
 * fait confiance à ces headers internes.
 */
@Slf4j
@Component
public class TenantFilter extends OncePerRequestFilter {

    private static final String TENANT_HEADER = "X-Tenant-ID";
    private static final String USER_HEADER   = "X-User-ID";

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {

        String tenantId = request.getHeader(TENANT_HEADER);
        String userId   = request.getHeader(USER_HEADER);

        if (tenantId == null || tenantId.isBlank()) {
            log.warn("Request without X-Tenant-ID header — path: {}", request.getRequestURI());
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Missing tenant context");
            return;
        }

        if (userId == null || userId.isBlank()) {
            log.warn("Request without X-User-ID header — path: {}", request.getRequestURI());
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Missing user context");
            return;
        }

        try {
            TenantContext.set(tenantId, userId);
            log.debug("Tenant context set — tenantId: {}, userId: {}", tenantId, userId);
            chain.doFilter(request, response);
        } finally {
            // CRITIQUE : toujours nettoyer pour éviter les leaks entre threads (thread pool)
            TenantContext.clear();
        }
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        // Actuator health check — pas de tenant requis
        return request.getRequestURI().startsWith("/actuator");
    }
}