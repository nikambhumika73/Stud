package com.studenthelp.backend.security;

import com.studenthelp.backend.common.ApiErrorResponse;
import com.studenthelp.backend.common.DomainException;
import com.studenthelp.backend.common.RequestTraceFilter;
import com.studenthelp.backend.tenant.TenantContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    public static final String TENANT_HEADER = "X-Tenant-ID";

    private final JwtService jwtService;
    private final TokenBlocklistStore blocklistStore;
    private final ObjectMapper objectMapper;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            TokenBlocklistStore blocklistStore,
            ObjectMapper objectMapper
    ) {
        this.jwtService = jwtService;
        this.blocklistStore = blocklistStore;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        try {
            String headerTenant = request.getHeader(TENANT_HEADER);
            if (headerTenant != null && !headerTenant.isBlank()) {
                TenantContext.setInstitutionId(headerTenant);
            } else {
                TenantContext.setInstitutionId(TenantContext.DEFAULT_TENANT_ID);
            }

            String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                String token = authHeader.substring(7).trim();
                JwtService.VerifiedClaims claims = jwtService.verify(token);
                if (blocklistStore.isRevoked(claims.jti(), claims.userId(), claims.issuedAtEpochSec())) {
                    writeUnauthorized(response, "Session has been revoked or expired. Please sign in again.");
                    return;
                }
                if (headerTenant != null && !headerTenant.isBlank() && !headerTenant.equals(claims.institutionId())) {
                    writeForbidden(response, "Cross-tenant access denied.");
                    return;
                }
                TenantContext.setInstitutionId(claims.institutionId());
                UserPrincipal principal = new UserPrincipal(
                        claims.userId(),
                        claims.institutionId(),
                        claims.name(),
                        claims.email(),
                        claims.role(),
                        claims.companyId(),
                        claims.rollNo(),
                        true,
                        claims.jti(),
                        claims.issuedAtEpochSec()
                );
                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }

            filterChain.doFilter(request, response);
        } catch (DomainException ex) {
            SecurityContextHolder.clearContext();
            writeError(response, ex.getStatus(), ex.getCode(), ex.getMessage());
        } finally {
            SecurityContextHolder.clearContext();
            TenantContext.clear();
        }
    }

    private void writeUnauthorized(HttpServletResponse response, String message) throws IOException {
        writeError(response, HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", message);
    }

    private void writeForbidden(HttpServletResponse response, String message) throws IOException {
        writeError(response, HttpStatus.FORBIDDEN, "FORBIDDEN", message);
    }

    private void writeError(HttpServletResponse response, HttpStatus status, String code, String message)
            throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        ApiErrorResponse payload = ApiErrorResponse.of(
                message,
                code,
                List.of(),
                MDC.get(RequestTraceFilter.TRACE_ID_KEY)
        );
        response.getWriter().write(objectMapper.writeValueAsString(payload));
    }
}
