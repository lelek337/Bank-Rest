package com.example.bankcards.service;

import com.example.bankcards.config.JwtProperties;
import com.example.bankcards.exception.InvalidJwtAuthException;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.User;

import java.util.Collections;
import java.util.Date;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@ExtendWith(MockitoExtension.class)
class JwtServiceTest {

    private JwtProperties props(String secret, long expirationMs) {
        JwtProperties properties = new JwtProperties();
        properties.setSecret(secret);
        properties.setExpiration(expirationMs);
        return properties;
    }

    private User user(String username, String role) {
        GrantedAuthority authority = () -> role;
        return new User(username, "password", List.of(authority));
    }

    @Test
    @DisplayName("generateToken: генерирует валидный JWT c subject и кастомным claim role")
    void generateToken_containsUsernameAndRole() {
        JwtProperties properties = props("my-super-secret-key-my-super-secret-key", 3600_000L);
        JwtService jwtService = new JwtService(properties);

        User userDetails = user("john", "ROLE_ADMIN");

        String token = jwtService.generateToken(userDetails);

        assertThat(token).isNotBlank();

        String username = jwtService.extractUsername(token);
        assertThat(username).isEqualTo("john");

        String role = jwtService.extractClaim(token, claims -> claims.get("role", String.class));
        assertThat(role).isEqualTo("ROLE_ADMIN");
    }

    @Test
    @DisplayName("generateToken: если нет авторитетов, claim role = null")
    void generateToken_withoutAuthorities_roleIsNull() {
        JwtProperties properties = props("another-secret-key-another-secret-key", 3600_000L);
        JwtService jwtService = new JwtService(properties);

        User userDetails = new User("no_roles", "pwd", Collections.emptyList());

        String token = jwtService.generateToken(userDetails);

        String role = jwtService.extractClaim(token, claims -> claims.get("role", String.class));
        assertThat(role).isNull();
    }

    @Test
    @DisplayName("isTokenValid: true для токена с тем же username и неистёкшим сроком")
    void isTokenValid_trueForValidTokenAndUser() {
        JwtProperties properties = props("valid-secret-key-valid-secret-key", 3600_000L);
        JwtService jwtService = new JwtService(properties);

        User userDetails = user("john", "ROLE_USER");

        String token = jwtService.generateToken(userDetails);

        boolean valid = jwtService.isTokenValid(token, userDetails);
        assertThat(valid).isTrue();
    }

    @Test
    @DisplayName("isTokenValid: false, если username из токена не совпадает с UserDetails")
    void isTokenValid_falseForDifferentUsername() {
        JwtProperties properties = props("valid-secret-key-valid-secret-key-2", 3600_000L);
        JwtService jwtService = new JwtService(properties);

        User realUser = user("john", "ROLE_USER");
        String token = jwtService.generateToken(realUser);

        User anotherUser = user("jane", "ROLE_USER");

        boolean valid = jwtService.isTokenValid(token, anotherUser);
        assertThat(valid).isFalse();
    }

    @Test
    @DisplayName("isTokenValid: истёкший токен -> InvalidJwtAuthException")
    void isTokenValid_expiredToken_throwsInvalidJwtAuthException() throws InterruptedException {
        JwtProperties properties = props("short-exp-secret-short-exp-secret", 1L);
        JwtService jwtService = new JwtService(properties);

        User userDetails = user("john", "ROLE_USER");
        String token = jwtService.generateToken(userDetails);

        Thread.sleep(5);

        assertThatThrownBy(() -> jwtService.isTokenValid(token, userDetails))
                .isInstanceOf(InvalidJwtAuthException.class)
                .hasMessageContaining("JWT is invalid: JWT expired");
    }

    @Test
    @DisplayName("extractUsername: корректно достаёт subject (username)")
    void extractUsername_returnsSubject() {
        JwtProperties properties = props("username-secret-key-username-secret-key", 3600_000L);
        JwtService jwtService = new JwtService(properties);

        User userDetails = user("alice", "ROLE_ADMIN");
        String token = jwtService.generateToken(userDetails);

        String username = jwtService.extractUsername(token);
        assertThat(username).isEqualTo("alice");
    }

    @Test
    @DisplayName("extractClaim: может извлечь произвольный claim (например, expiration)")
    void extractClaim_canExtractExpiration() {
        JwtProperties properties = props("expiration-secret-key-expiration-secret", 3600_000L);
        JwtService jwtService = new JwtService(properties);

        User userDetails = user("bob", "ROLE_USER");
        String token = jwtService.generateToken(userDetails);

        Date expiration = jwtService.extractClaim(token, Claims::getExpiration);
        assertThat(expiration).isAfter(new Date());
    }

    @Test
    @DisplayName("extractAllClaims: при невалидном токене выбрасывает InvalidJwtAuthException с сообщением JWT is invalid")
    void extractAllClaims_invalidToken_throwsInvalidJwtAuthException() {
        JwtProperties properties = props("invalid-secret-key-invalid-secret-key", 3600_000L);
        JwtService jwtService = new JwtService(properties);

        String invalidToken = "this-is-not-a-jwt";

        assertThatThrownBy(() -> jwtService.extractUsername(invalidToken))
                .isInstanceOf(InvalidJwtAuthException.class)
                .hasMessageContaining("JWT is invalid");
    }
}