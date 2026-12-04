package com.studenthelp.backend.security;

import com.studenthelp.backend.common.ApiErrorResponse;
import com.studenthelp.backend.common.RequestTraceFilter;
import com.studenthelp.backend.config.AppProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.List;

@Component
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimiter rateLimiter;
    private final AppProperties properties;
    private final ObjectMapper objectMapper;

    public RateLimitFilter(RateLimiter rateLimiter, AppProperties properties, ObjectMapper objectMapper) {
        this.rateLimiter = rateLimiter;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String path = request.getRequestURI();
        if (path.startsWith("/api/v1/auth/") || path.equals("/api/v1/companies/register")) {
            String clientIp = request.getRemoteAddr() != null ? request.getRemoteAddr() : "unknown";
            String tenant = request.getHeader("X-Tenant-ID");
            String key = (tenant != null ? tenant : "t-101") + ":" + clientIp + ":" + path;
            boolean allowed = rateLimiter.allow(
                    key,
                    properties.getRateLimit().getAuthMaxRequests(),
                    properties.getRateLimit().getWindowSeconds()
            );
            if (!allowed) {
                response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                ApiErrorResponse body = ApiErrorResponse.of(
                        "Too many requests. Please try again shortly.",
                        "RATE_LIMITED",
                        List.of(),
                        MDC.get(RequestTraceFilter.TRACE_ID_KEY)
                );
                response.getWriter().write(objectMapper.writeValueAsString(body));
                return;
            }
        }
        filterChain.doFilter(request, response);
    }
}
