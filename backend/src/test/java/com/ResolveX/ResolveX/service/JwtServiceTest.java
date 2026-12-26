package com.ResolveX.ResolveX.service;

import com.ResolveX.ResolveX.entity.User;
import com.ResolveX.ResolveX.entity.UserRole;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    private static final String TEST_SECRET = Base64.getEncoder()
            .encodeToString("0123456789abcdef0123456789abcdef".getBytes(StandardCharsets.UTF_8));

    private final JwtService jwtService = new JwtService(TEST_SECRET, 60_000L);

    @Test
    void signedHs256JwsTokenRoundTripsSuccessfully() {
        User user = new User("Demo", "demo@example.test", "unused", UserRole.USER);
        UserDetails details = new org.springframework.security.core.userdetails.User(
                user.getEmail(),
                "unused",
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );

        String token = jwtService.generateToken(user);
        assertEquals(3, token.split("\\.").length);
        assertEquals("demo@example.test", jwtService.extractUsername(token));
        assertEquals("USER", jwtService.extractRole(token));
        assertTrue(jwtService.isTokenValid(token, details));
    }

    @Test
    void compactJweTokenIsRejectedByParseSignedClaims() {
        UserDetails details = new org.springframework.security.core.userdetails.User(
                "demo@example.test",
                "unused",
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );
        Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
        String jweHeader = encoder.encodeToString(
                "{\"alg\":\"RSA-OAEP\",\"enc\":\"A256GCM\",\"zip\":\"DEF\"}".getBytes(StandardCharsets.UTF_8)
        );
        String dummyPart = encoder.encodeToString("dummy".getBytes(StandardCharsets.UTF_8));
        // 5-part compact JWE token format
        String compactJwe = String.join(".", jweHeader, dummyPart, dummyPart, dummyPart, dummyPart);

        assertThrows(JwtException.class, () -> jwtService.extractUsername(compactJwe));
        assertFalse(jwtService.isTokenValid(compactJwe, details));
    }
}
