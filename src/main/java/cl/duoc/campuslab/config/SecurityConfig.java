
package cl.duoc.campuslab.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;

import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;

import org.springframework.security.web.SecurityFilterChain;

import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}")
    private String issuerUri;

    @Value("${campuslab.security.audience}")
    private String audience;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http)
            throws Exception {

        http
                .cors(cors -> cors.configurationSource(
                        corsConfigurationSource()
                ))

                .csrf(csrf -> csrf.disable())

                .sessionManagement(sm ->
                        sm.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .authorizeHttpRequests(auth -> auth

                        // =====================================
                        // SOLICITUDES CORS
                        // =====================================

                        .requestMatchers(
                                HttpMethod.OPTIONS, "/**"
                        ).permitAll()

                        // =====================================
                        // HEALTH CHECK
                        // =====================================

                        .requestMatchers(
                                "/actuator/health"
                        ).permitAll()

                        // =====================================
                        // RESERVAS
                        // =====================================

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/bookings",
                                "/api/bookings/**"
                        ).hasAnyRole(
                                "ESTUDIANTE",
                                "TECNICO",
                                "ADMIN"
                        )

                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/bookings"
                        ).hasAnyRole(
                                "ESTUDIANTE",
                                "TECNICO",
                                "ADMIN"
                        )

                        .requestMatchers(
                                HttpMethod.PUT,
                                "/api/bookings/*/status"
                        ).hasAnyRole(
                                "TECNICO",
                                "ADMIN"
                        )

                        .requestMatchers(
                                "/api/bookings",
                                "/api/bookings/**"
                        ).denyAll()

                        // =====================================
                        // ADMINISTRACION RABBITMQ
                        // =====================================

                        .requestMatchers(
                                "/api/rabbit",
                                "/api/rabbit/**"
                        ).hasRole("ADMIN")

                        // =====================================
                        // CATALOGO
                        // =====================================

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/catalog/resources",
                                "/api/catalog/resources/*"
                        ).hasAnyRole(
                                "ESTUDIANTE",
                                "TECNICO",
                                "ADMIN"
                        )

                        .requestMatchers(
                                "/api/catalog",
                                "/api/catalog/**"
                        ).hasAnyRole(
                                "ADMIN",
                                "TECNICO"
                        )

                        // =====================================
                        // REPORTES
                        // =====================================

                        .requestMatchers(
                                "/api/report",
                                "/api/report/**"
                        ).hasRole("ADMIN")

                        // =====================================
                        // AUDITORIA
                        // =====================================

                        .requestMatchers(
                                "/api/audit",
                                "/api/audit/**"
                        ).hasAnyRole(
                                "ADMIN",
                                "AUDITOR"
                        )

                        // =====================================
                        // ADMINISTRACION KAFKA
                        // SOLO ADMINISTRADORES
                        // =====================================

                        .requestMatchers(
                                "/api/kafka",
                                "/api/kafka/**"
                        ).hasRole("ADMIN")

                        // =====================================
                        // RESTO DE SOLICITUDES
                        // =====================================

                        // =====================================
                        // MONITOR DE NOTIFICACIONES
                        // SOLO ADMINISTRADORES
                        // =====================================

                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/notify/history"
                        ).hasRole("ADMIN")

                        .requestMatchers(
                                "/api/notify",
                                "/api/notify/**"
                        ).denyAll()

                        .anyRequest().authenticated()
                )

                .oauth2ResourceServer(oauth2 -> oauth2

                        .jwt(jwt -> jwt.jwtAuthenticationConverter(
                                new AzureRolesConverter()
                        ))

                        .authenticationEntryPoint(
                                new BearerTokenAuthenticationEntryPoint()
                        )

                        .accessDeniedHandler(
                                new BearerTokenAccessDeniedHandler()
                        )
                );

        return http.build();
    }

    // ==========================================
    // VALIDACION JWT
    // ==========================================

    @Bean
    public JwtDecoder jwtDecoder() {

        NimbusJwtDecoder jwtDecoder =
                NimbusJwtDecoder.withIssuerLocation(
                        issuerUri
                ).build();

        OAuth2TokenValidator<Jwt> issuerValidator =
                JwtValidators.createDefaultWithIssuer(
                        issuerUri
                );

        OAuth2TokenValidator<Jwt> audienceValidator =
                new AudienceValidator(audience);

        jwtDecoder.setJwtValidator(
                new DelegatingOAuth2TokenValidator<>(
                        issuerValidator,
                        audienceValidator
                )
        );

        return jwtDecoder;
    }

    // ==========================================
    // CONFIGURACION CORS
    // ==========================================

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {

        CorsConfiguration config =
                new CorsConfiguration();

        // Origenes autorizados de CampusLab.

        config.setAllowedOrigins(List.of(
                "http://localhost:4200",
                "https://main.d35pphk36jv08s.amplifyapp.com",
                "https://zczd4g13qg.execute-api.us-east-1.amazonaws.com",
                "https://34-204-207-57.sslip.io"
        ));

        // Metodos HTTP permitidos.
        // PATCH permite aumentar particiones Kafka.

        config.setAllowedMethods(List.of(
                "GET",
                "POST",
                "PUT",
                "PATCH",
                "DELETE",
                "OPTIONS"
        ));

        config.setAllowedHeaders(List.of(
                "Authorization",
                "Content-Type",
                "Accept"
        ));

        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration(
                "/**",
                config
        );

        return source;
    }
}
