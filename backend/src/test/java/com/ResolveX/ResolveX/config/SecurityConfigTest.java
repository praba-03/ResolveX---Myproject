package com.ResolveX.ResolveX.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.CorsConfiguration;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SecurityConfigTest {

    @Test
    void acceptsValidExplicitOriginsAndMatchesThemExactly() {
        List<String> origins = List.of(
                "http://localhost:5173",
                "http://127.0.0.1:5173",
                "https://app.example.com"
        );

        CorsConfiguration configuration = getCorsConfiguration(String.join(", ", origins));

        assertEquals(origins, configuration.getAllowedOrigins());
        for (String origin : origins) {
            assertEquals(origin, configuration.checkOrigin(origin));
        }
        assertNull(configuration.checkOrigin("https://other.example.com"));
    }

    @Test
    void rejectsLiteralAndWildcardLikeOrigins() {
        for (String value : List.of(
                "*",
                "https://*.example.com",
                "https://app.example.com,*"
        )) {
            assertThrows(IllegalArgumentException.class, () -> getCorsConfiguration(value));
        }
    }

    @Test
    void rejectsEmptyOriginEntries() {
        for (String value : List.of(
                "",
                " ",
                "http://localhost:5173,",
                "http://localhost:5173,,https://app.example.com"
        )) {
            assertThrows(IllegalArgumentException.class, () -> getCorsConfiguration(value));
        }
    }

    @Test
    void rejectsMalformedOrNonOriginUris() {
        for (String value : List.of(
                "not-an-origin",
                "ftp://app.example.com",
                "https://app.example.com/path",
                "https://user@app.example.com",
                "https://app.example.com:65536"
        )) {
            assertThrows(IllegalArgumentException.class, () -> getCorsConfiguration(value));
        }
    }

    private CorsConfiguration getCorsConfiguration(String allowedOrigins) {
        SecurityConfig securityConfig = new SecurityConfig(null, null, allowedOrigins);
        return securityConfig.corsConfigurationSource()
                .getCorsConfiguration(new MockHttpServletRequest("GET", "/api/incidents"));
    }
}
