
package com.ResolveX.ResolveX.config;

import com.ResolveX.ResolveX.service.CustomUserDetailsService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.List;

@Configuration
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final CustomUserDetailsService userDetailsService;
    private final String allowedOrigins;

    public SecurityConfig(
            JwtAuthenticationFilter jwtAuthenticationFilter,
            CustomUserDetailsService userDetailsService,
            @Value("${app.cors.allowed-origins}") String allowedOrigins
    ) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.userDetailsService = userDetailsService;
        this.allowedOrigins = allowedOrigins;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration configuration
    ) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    public AuthenticationProvider authenticationProvider(
            PasswordEncoder passwordEncoder
    ) {
        DaoAuthenticationProvider provider =
                new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return provider;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            AuthenticationProvider authenticationProvider
    ) throws Exception {

        http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authenticationProvider(authenticationProvider)
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((request, response, authException) -> {
                            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                            response.setContentType("application/json");
                            response.getWriter().write("{\"message\":\"Unauthorized\"}");
                        })
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                            response.setContentType("application/json");
                            response.getWriter().write("{\"message\":\"Forbidden\"}");
                        })
                )
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/register").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()

                        .requestMatchers(HttpMethod.POST, "/api/incidents")
                        .hasAnyRole("ADMIN", "USER")

                        .requestMatchers(HttpMethod.GET, "/api/incidents/*/comments")
                        .hasAnyRole("ADMIN", "USER", "TECHNICIAN")

                        .requestMatchers(HttpMethod.POST, "/api/incidents/*/comments")
                        .hasAnyRole("ADMIN", "USER", "TECHNICIAN")

                        .requestMatchers(HttpMethod.GET, "/api/incidents/*/activity")
                        .hasAnyRole("ADMIN", "USER", "TECHNICIAN")

                        .requestMatchers(HttpMethod.GET, "/api/incidents",
                                "/api/incidents/**")
                        .hasAnyRole("ADMIN", "USER", "TECHNICIAN")

                        .requestMatchers(HttpMethod.PUT, "/api/incidents/**")
                        .hasAnyRole("ADMIN", "USER")

                        .requestMatchers(HttpMethod.PATCH, "/api/incidents/*/assign")
                        .hasRole("ADMIN")

                        .requestMatchers(HttpMethod.PATCH, "/api/incidents/*/status")
                        .hasAnyRole("ADMIN", "TECHNICIAN")

                        .requestMatchers(HttpMethod.DELETE, "/api/incidents/**")
                        .hasAnyRole("ADMIN", "USER")

                        .requestMatchers(HttpMethod.GET, "/api/technicians")
                        .hasRole("ADMIN")

                        .requestMatchers(HttpMethod.GET, "/api/technicians/team")
                        .hasRole("ADMIN")

                        .requestMatchers(HttpMethod.POST, "/api/technicians")
                        .hasRole("ADMIN")

                        .requestMatchers(HttpMethod.POST,
                                "/api/technicians/*/account")
                        .hasRole("ADMIN")

                        .requestMatchers(HttpMethod.PATCH,
                                "/api/technicians/*/availability")
                        .hasRole("ADMIN")

                        .requestMatchers(HttpMethod.GET, "/api/users",
                                "/api/users/**")
                        .hasRole("ADMIN")

                        .requestMatchers(HttpMethod.PATCH, "/api/users/**")
                        .hasRole("ADMIN")

                        .requestMatchers(HttpMethod.GET, "/api/priorities")
                        .hasRole("ADMIN")

                        .requestMatchers(HttpMethod.GET, "/api/reports/**")
                        .hasRole("ADMIN")

                        .requestMatchers(HttpMethod.GET, "/api/notifications",
                                "/api/notifications/unread-count")
                        .hasAnyRole("ADMIN", "USER", "TECHNICIAN")

                        .requestMatchers(HttpMethod.PATCH, "/api/notifications/*/read",
                                "/api/notifications/read-all")
                        .hasAnyRole("ADMIN", "USER", "TECHNICIAN")

                        .anyRequest().authenticated()
                )
                .addFilterBefore(
                        jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(parseAllowedOrigins());

        configuration.setAllowedMethods(List.of(
                "GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"
        ));

        configuration.setAllowedHeaders(List.of("*"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/**", configuration);

        return source;
    }

    private List<String> parseAllowedOrigins() {
        if (allowedOrigins == null || allowedOrigins.isBlank()) {
            throw new IllegalArgumentException("At least one CORS origin must be configured");
        }

        List<String> origins = new ArrayList<>();
        for (String entry : allowedOrigins.split(",", -1)) {
            String origin = entry.trim();
            if (origin.isEmpty()) {
                throw new IllegalArgumentException("CORS origin entries must not be empty");
            }
            if (origin.contains("*")) {
                throw new IllegalArgumentException("Wildcard CORS origins are not allowed");
            }

            URI uri;
            try {
                uri = new URI(origin);
            } catch (URISyntaxException exception) {
                throw new IllegalArgumentException("CORS origins must be valid HTTP(S) origins", exception);
            }

            String scheme = uri.getScheme();
            int port = uri.getPort();
            if (scheme == null
                    || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))
                    || uri.getHost() == null
                    || uri.getRawUserInfo() != null
                    || (uri.getRawPath() != null && !uri.getRawPath().isEmpty())
                    || uri.getRawQuery() != null
                    || uri.getRawFragment() != null
                    || port == 0
                    || port > 65535) {
                throw new IllegalArgumentException("CORS origins must be valid HTTP(S) origins");
            }

            origins.add(origin);
        }
        return List.copyOf(origins);
    }
}
