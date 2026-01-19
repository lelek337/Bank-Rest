package com.example.bankcards.service;

import com.example.bankcards.dto.AuthRequest;
import com.example.bankcards.dto.AuthResponse;
import com.example.bankcards.dto.RegisterUserRequest;
import com.example.bankcards.entity.Role;
import com.example.bankcards.entity.User;
import com.example.bankcards.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceImplTest {

    private final AuthenticationManager authenticationManager = mock(AuthenticationManager.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final JwtService jwtService = mock(JwtService.class);

    private final AuthenticationServiceImpl authenticationService =
            new AuthenticationServiceImpl(authenticationManager, userRepository, passwordEncoder, jwtService);

    @Test
    @DisplayName("Успешный логин: аутентифицирует, находит пользователя и возвращает AuthResponse")
    void login_success() {
        AuthRequest request = AuthRequest.builder()
                .username("john")
                .password("password")
                .build();

        User user = new User();
        user.setId(1L);
        user.setUsername("john");
        user.setPassword("encoded");
        user.setRole(Role.ROLE_ADMIN);

        when(userRepository.findByUsername("john"))
                .thenReturn(Optional.of(user));
        when(jwtService.generateToken(any()))
                .thenReturn("jwt-token");

        AuthResponse response = authenticationService.login(request);

        ArgumentCaptor<UsernamePasswordAuthenticationToken> authCaptor =
                ArgumentCaptor.forClass(UsernamePasswordAuthenticationToken.class);
        verify(authenticationManager).authenticate(authCaptor.capture());
        assertThat(authCaptor.getValue().getPrincipal()).isEqualTo("john");
        assertThat(authCaptor.getValue().getCredentials()).isEqualTo("password");

        assertThat(response.getToken()).isEqualTo("jwt-token");
        assertThat(response.getUsername()).isEqualTo("john");
        assertThat(response.getRole()).isEqualTo("ROLE_ADMIN");
    }

    @Test
    @DisplayName("Пользователь не найден после успешной аутентификации -> EntityNotFoundException")
    void login_userNotFound_throwsEntityNotFound() {
        AuthRequest request = AuthRequest.builder()
                .username("missing")
                .password("password")
                .build();

        when(userRepository.findByUsername("missing"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> authenticationService.login(request))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Пользователь не найден");
    }

    @Test
    @DisplayName("Неверные учётные данные -> BadCredentialsException от AuthenticationManager")
    void login_badCredentials_propagatesException() {
        AuthRequest request = AuthRequest.builder()
                .username("john")
                .password("wrong")
                .build();

        doThrow(new BadCredentialsException("Bad credentials"))
                .when(authenticationManager)
                .authenticate(any(UsernamePasswordAuthenticationToken.class));

        assertThatThrownBy(() -> authenticationService.login(request))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessage("Bad credentials");

        verify(userRepository, never()).findByUsername(anyString());
        verify(jwtService, never()).generateToken(any());
    }

    @Test
    @DisplayName("Успешная регистрация: шифрует пароль, сохраняет пользователя, возвращает AuthResponse")
    void register_success() {
        RegisterUserRequest request = RegisterUserRequest.builder()
                .username("new_user")
                .password("password123")
                .email("new@example.com")
                .role(null)
                .build();

        when(userRepository.existsByUsername("new_user")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("encoded-pass");

        User saved = new User();
        saved.setId(1L);
        saved.setUsername("new_user");
        saved.setPassword("encoded-pass");
        saved.setEmail("new@example.com");
        saved.setRole(Role.ROLE_USER);

        when(userRepository.save(any(User.class))).thenReturn(saved);
        when(jwtService.generateToken(any())).thenReturn("jwt-token");

        AuthResponse response = authenticationService.registerUser(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        User toSave = userCaptor.getValue();
        assertThat(toSave.getUsername()).isEqualTo("new_user");
        assertThat(toSave.getPassword()).isEqualTo("encoded-pass");
        assertThat(toSave.getEmail()).isEqualTo("new@example.com");
        assertThat(toSave.getRole()).isEqualTo(Role.ROLE_USER); // default

        assertThat(response.getToken()).isEqualTo("jwt-token");
        assertThat(response.getUsername()).isEqualTo("new_user");
        assertThat(response.getRole()).isEqualTo("ROLE_USER");
    }

    @Test
    @DisplayName("Регистрация с заданной ролью -> используется переданная роль")
    void register_withExplicitRole() {
        RegisterUserRequest request = RegisterUserRequest.builder()
                .username("manager")
                .password("password123")
                .email("manager@example.com")
                .role(Role.ROLE_ADMIN)
                .build();

        when(userRepository.existsByUsername("manager")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("encoded-pass");

        User saved = new User();
        saved.setId(10L);
        saved.setUsername("manager");
        saved.setPassword("encoded-pass");
        saved.setEmail("manager@example.com");
        saved.setRole(Role.ROLE_ADMIN);

        when(userRepository.save(any(User.class))).thenReturn(saved);
        when(jwtService.generateToken(any())).thenReturn("jwt-token-2");

        AuthResponse response = authenticationService.registerUser(request);

        assertThat(response.getRole()).isEqualTo("ROLE_ADMIN");
    }

    @Test
    @DisplayName("Регистрация с занятым username -> IllegalArgumentException(Username уже используется)")
    void register_usernameAlreadyExists_throwsIllegalArgument() {
        RegisterUserRequest request = RegisterUserRequest.builder()
                .username("existing")
                .password("password123")
                .email("existing@example.com")
                .build();

        when(userRepository.existsByUsername("existing")).thenReturn(true);

        assertThatThrownBy(() -> authenticationService.registerUser(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Username уже используется");

        verify(userRepository, never()).save(any(User.class));
        verify(jwtService, never()).generateToken(any());
    }
}