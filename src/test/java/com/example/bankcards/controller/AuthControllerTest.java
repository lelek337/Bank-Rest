package com.example.bankcards.controller;

import com.example.bankcards.TestAuthSecurityConfig;
import com.example.bankcards.dto.AuthRequest;
import com.example.bankcards.dto.AuthResponse;
import com.example.bankcards.dto.RegisterUserRequest;
import com.example.bankcards.exception.GlobalExceptionHandler;
import com.example.bankcards.service.AuthenticationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AuthController.class)
@ContextConfiguration(classes = {
        AuthController.class,
        TestAuthSecurityConfig.class,
        GlobalExceptionHandler.class
})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AuthenticationService authenticationService;

    @Autowired
    private ObjectMapper objectMapper;

    private static final String BASE_URL = "/api/auth";

    @Test
    @DisplayName("Успешный логин возвращает 200 и тело с токеном")
    void login_success() throws Exception {
        AuthRequest request = AuthRequest.builder()
                .username("john_doe")
                .password("password123")
                .build();

        AuthResponse response = AuthResponse.builder()
                .token("jwt-token")
                .build();

        given(authenticationService.login(any(AuthRequest.class))).willReturn(response);

        mockMvc.perform(post(BASE_URL + "/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt-token"));
    }

    @Test
    @DisplayName("Невалидный запрос -> 400 / Validation failed")
    void login_validationError() throws Exception {
        AuthRequest request = AuthRequest.builder()
                .username("")
                .password("")
                .build();

        mockMvc.perform(post(BASE_URL + "/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Validation failed"))
                .andExpect(jsonPath("$.path").value("/api/auth/login"));
    }

    @Test
    @DisplayName("Пользователь не найден -> 404 / Entity not found")
    void login_userNotFound() throws Exception {
        AuthRequest request = AuthRequest.builder()
                .username("missing")
                .password("password")
                .build();

        given(authenticationService.login(any(AuthRequest.class)))
                .willThrow(new EntityNotFoundException("Пользователь не найден"));

        mockMvc.perform(post(BASE_URL + "/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Entity not found"))
                .andExpect(jsonPath("$.message").value("Пользователь не найден"))
                .andExpect(jsonPath("$.path").value("/api/auth/login"));
    }

    @Test
    @DisplayName("Неверные учётные данные -> 500 / Internal server error (пока нет спец‑хендлера)")
    void login_badCredentials() throws Exception {
        AuthRequest request = AuthRequest.builder()
                .username("john")
                .password("wrong")
                .build();

        given(authenticationService.login(any(AuthRequest.class)))
                .willThrow(new org.springframework.security.authentication.BadCredentialsException("Bad credentials"));

        mockMvc.perform(post(BASE_URL + "/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.error").value("Internal server error"))
                .andExpect(jsonPath("$.message").value("Bad credentials"))
                .andExpect(jsonPath("$.path").value("/api/auth/login"));
    }

    @Test
    @DisplayName("Успешная регистрация возвращает 200 и тело с токеном")
    void register_success() throws Exception {
        RegisterUserRequest request = RegisterUserRequest.builder()
                .username("new_user")
                .password("password123")
                .email("new_user@example.com")
                .build();

        AuthResponse response = AuthResponse.builder()
                .token("jwt-token-register")
                .build();

        given(authenticationService.registerUser(any(RegisterUserRequest.class)))
                .willReturn(response);

        mockMvc.perform(post(BASE_URL + "/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt-token-register"));
    }

    @Test
    @DisplayName("Невалидный запрос -> 400 / Validation failed")
    void register_validationError() throws Exception {
        RegisterUserRequest request = RegisterUserRequest.builder()
                .username("")
                .password("short")
                .email("not-email")
                .build();

        mockMvc.perform(post(BASE_URL + "/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Validation failed"))
                .andExpect(jsonPath("$.path").value("/api/auth/register"));
    }

    @Test
    @DisplayName("Username уже используется -> 400 / Validation failed")
    void register_usernameAlreadyExists() throws Exception {
        RegisterUserRequest request = RegisterUserRequest.builder()
                .username("existing")
                .password("password123")
                .email("existing@example.com")
                .build();

        given(authenticationService.registerUser(any(RegisterUserRequest.class)))
                .willThrow(new IllegalArgumentException("Username уже используется"));

        mockMvc.perform(post(BASE_URL + "/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Validation failed"))
                .andExpect(jsonPath("$.message").value("Username уже используется"))
                .andExpect(jsonPath("$.path").value("/api/auth/register"));
    }
}