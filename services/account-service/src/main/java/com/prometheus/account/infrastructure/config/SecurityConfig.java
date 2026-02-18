package com.prometheus.account.infrastructure.config;

import com.prometheus.account.infrastructure.security.AuditLogFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;

import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.beans.factory.annotation.Value;
import java.util.Collection;

import java.util.List;
import java.util.Map;

/**
 * Security configuration for OAuth2 JWT authentication with Casdoor.
 * 
 * Features:
 * - JWT token validation via Casdoor OIDC
 * - Role extraction from Casdoor tokens
 * - Stateless sessions (no JSESSIONID, no CSRF needed)
 * - Security headers (CSP, X-Frame-Options, HSTS, Referrer-Policy)
 * - Audit logging filter
 * - Method-level security with @PreAuthorize
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

    private final AuditLogFilter auditLogFilter;

    public SecurityConfig(AuditLogFilter auditLogFilter) {
        this.auditLogFilter = auditLogFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // ── CSRF ─────────────────────────────────────────────────────
                // Disabled: stateless JWT API with no cookies = no CSRF risk.
                // SPA sends bearer tokens in Authorization header, not cookies.
                .csrf(csrf -> csrf.disable())

                // ── Sessions ─────────────────────────────────────────────────
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                // ── Security Headers ─────────────────────────────────────────
                .headers(headers -> headers
                        // Prevent clickjacking
                        .frameOptions(frame -> frame.deny())
                        // Content-Security-Policy: restrict resource loading
                        .contentSecurityPolicy(csp -> csp
                                .policyDirectives("default-src 'self'; frame-ancestors 'none'; form-action 'self'"))
                        // Referrer policy
                        .referrerPolicy(referrer -> referrer
                                .policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                        // Disable content type sniffing
                        .contentTypeOptions(ct -> {
                        })
                        // Permissions-Policy (formerly Feature-Policy)
                        .permissionsPolicy(pp -> pp.policy("geolocation=(), camera=(), microphone=()")))

                // ── Authorization ────────────────────────────────────────────
                .authorizeHttpRequests(auth -> auth
                        // Public endpoints
                        .requestMatchers(
                                "/actuator/health",
                                "/actuator/info",
                                "/api-docs/**",
                                "/swagger-ui/**",
                                "/swagger-ui.html")
                        .permitAll()

                        // All other endpoints require authentication
                        .anyRequest().authenticated())

                // ── OAuth2 Resource Server (JWT) ─────────────────────────────
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt
                                .decoder(jwtDecoder(null))
                                .jwtAuthenticationConverter(jwtAuthenticationConverter())))

                // ── CORS ─────────────────────────────────────────────────────
                .cors(org.springframework.security.config.Customizer.withDefaults())

                // ── Audit Logging Filter ─────────────────────────────────────
                .addFilterAfter(auditLogFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public JwtDecoder jwtDecoder(@Value("${spring.security.oauth2.resourceserver.jwt.jwk-set-uri}") String jwkSetUri) {
        log.info("Creating JwtDecoder with JWK Set URI: {}", jwkSetUri);
        return NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();
    }

    @Bean
    public org.springframework.web.cors.CorsConfigurationSource corsConfigurationSource(
            @org.springframework.beans.factory.annotation.Value("${cors.allowed-origins:*}") String allowedOrigins) {

        org.springframework.web.cors.CorsConfiguration configuration = new org.springframework.web.cors.CorsConfiguration();

        if ("*".equals(allowedOrigins)) {
            configuration.setAllowedOrigins(List.of("*"));
        } else {
            configuration.setAllowedOrigins(List.of(allowedOrigins.split(",")));
        }

        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setExposedHeaders(List.of("Content-Disposition"));

        org.springframework.web.cors.UrlBasedCorsConfigurationSource source = new org.springframework.web.cors.UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);

        return source;
    }

    /**
     * Convert JWT to Spring Security authorities.
     * 
     * Casdoor stores roles in multiple possible locations:
     * 1. token.roles[] - array of role objects with "name" field
     * 2. token.groups[] - array of group names
     * 3. token.tag - single role string
     * 
     * This converter extracts roles from all available sources.
     */
    private JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Collection<GrantedAuthority> authorities = new java.util.ArrayList<>();

            // 1. Extract from "roles" claim (Casdoor role objects)
            Object rolesObj = jwt.getClaim("roles");
            if (rolesObj instanceof Collection<?> roles) {
                for (Object role : roles) {
                    if (role instanceof Map<?, ?> roleMap) {
                        Object roleName = roleMap.get("name");
                        if (roleName != null) {
                            authorities.add(new SimpleGrantedAuthority(
                                    "ROLE_" + roleName.toString().toUpperCase()));
                        }
                    } else if (role instanceof String roleName) {
                        authorities.add(new SimpleGrantedAuthority(
                                "ROLE_" + roleName.toUpperCase()));
                    }
                }
            }

            // 2. Extract from "groups" claim (Casdoor group names)
            Object groupsObj = jwt.getClaim("groups");
            if (groupsObj instanceof Collection<?> groups) {
                for (Object group : groups) {
                    if (group instanceof String groupName) {
                        authorities.add(new SimpleGrantedAuthority(
                                "ROLE_" + groupName.toUpperCase()));
                    }
                }
            }

            // 3. Extract from "tag" claim (single role fallback)
            String tag = jwt.getClaim("tag");
            if (tag != null && !tag.isBlank()) {
                authorities.add(new SimpleGrantedAuthority(
                        "ROLE_" + tag.toUpperCase()));
            }

            // 4. Fallback: if no roles found, assign default USER role
            if (authorities.isEmpty()) {
                authorities.add(new SimpleGrantedAuthority("ROLE_USER"));
            }

            return authorities;
        });

        return converter;
    }
}
