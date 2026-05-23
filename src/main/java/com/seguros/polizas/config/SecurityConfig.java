package com.seguros.polizas.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.seguros.polizas.exception.ErrorResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Configuration
public class SecurityConfig {

    private static final List<String> PUBLIC_PATHS = List.of(
            "/core-mock/",
            "/actuator/health",
            "/swagger-ui",
            "/v3/api-docs",
            "/h2-console"
    );

    @Bean
    public OncePerRequestFilter apiKeyFilter(
            @Value("${api.key}") String apiKey,
            ObjectMapper objectMapper) {

        return new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(HttpServletRequest request,
                                            HttpServletResponse response,
                                            FilterChain filterChain) throws ServletException, IOException {
                String uri = request.getRequestURI();
                boolean isPublic = PUBLIC_PATHS.stream().anyMatch(uri::startsWith);

                if (isPublic) {
                    filterChain.doFilter(request, response);
                    return;
                }

                String providedKey = request.getHeader("x-api-key");
                if (providedKey == null || !providedKey.equals(apiKey)) {
                    log.warn("Acceso denegado a {} - API Key inválida o ausente", uri);
                    response.setStatus(HttpStatus.UNAUTHORIZED.value());
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    ErrorResponse errorResponse = new ErrorResponse(
                            LocalDateTime.now(),
                            HttpStatus.UNAUTHORIZED.value(),
                            HttpStatus.UNAUTHORIZED.getReasonPhrase(),
                            "API Key inválida o ausente. Incluya el header 'x-api-key'.",
                            uri
                    );
                    objectMapper.writeValue(response.getWriter(), errorResponse);
                    return;
                }

                filterChain.doFilter(request, response);
            }
        };
    }
}
