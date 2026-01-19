package com.example.bankcards.service;

import com.example.bankcards.dto.CreateUserRequest;
import com.example.bankcards.dto.UpdateUserRequest;
import com.example.bankcards.dto.UserResponseDto;
import com.example.bankcards.entity.Role;
import com.example.bankcards.entity.User;
import com.example.bankcards.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;

import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserServiceImpl userService;

    @Test
    @DisplayName("createUserByAdmin: успешное создание с ролью по умолчанию ROLE_USER")
    void createUserByAdmin_success_defaultRoleUser() {
        CreateUserRequest request = CreateUserRequest.builder()
                .username("new_user")
                .password("password123")
                .role(null)
                .build();

        when(userRepository.existsByUsername("new_user")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("encoded-pass");

        User saved = new User();
        saved.setId(10L);
        saved.setUsername("new_user");
        saved.setPassword("encoded-pass");
        saved.setRole(Role.ROLE_USER);

        when(userRepository.save(any(User.class))).thenReturn(saved);

        UserResponseDto dto = userService.createUserByAdmin(request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User toSave = captor.getValue();

        assertThat(toSave.getUsername()).isEqualTo("new_user");
        assertThat(toSave.getPassword()).isEqualTo("encoded-pass");
        assertThat(toSave.getRole()).isEqualTo(Role.ROLE_USER);

        assertThat(dto.getId()).isEqualTo(10L);
        assertThat(dto.getUsername()).isEqualTo("new_user");
        assertThat(dto.getRole()).isEqualTo(Role.ROLE_USER);
    }

    @Test
    @DisplayName("createUserByAdmin: если username уже занят -> IllegalArgumentException")
    void createUserByAdmin_usernameExists_throwsIllegalArgument() {
        CreateUserRequest request = CreateUserRequest.builder()
                .username("existing")
                .password("pwd")
                .build();

        when(userRepository.existsByUsername("existing")).thenReturn(true);

        assertThatThrownBy(() -> userService.createUserByAdmin(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Username уже используется");

        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("createUserByAdmin: если в запросе передана роль -> она используется")
    void createUserByAdmin_withExplicitRole() {
        CreateUserRequest request = CreateUserRequest.builder()
                .username("manager")
                .password("pwd")
                .role(Role.ROLE_ADMIN)
                .build();

        when(userRepository.existsByUsername("manager")).thenReturn(false);
        when(passwordEncoder.encode("pwd")).thenReturn("encoded");

        User saved = new User();
        saved.setId(5L);
        saved.setUsername("manager");
        saved.setPassword("encoded");
        saved.setRole(Role.ROLE_ADMIN);

        when(userRepository.save(any(User.class))).thenReturn(saved);

        UserResponseDto dto = userService.createUserByAdmin(request);

        assertThat(dto.getRole()).isEqualTo(Role.ROLE_ADMIN);
    }

    @Test
    @DisplayName("getById: пользователь найден -> возвращается UserResponseDto")
    void getById_userFound() {
        User user = new User();
        user.setId(1L);
        user.setUsername("john");
        user.setEmail("john@example.com");
        user.setRole(Role.ROLE_USER);

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        UserResponseDto dto = userService.getById(1L);

        assertThat(dto.getId()).isEqualTo(1L);
        assertThat(dto.getUsername()).isEqualTo("john");
        assertThat(dto.getEmail()).isEqualTo("john@example.com");
        assertThat(dto.getRole()).isEqualTo(Role.ROLE_USER);
    }

    @Test
    @DisplayName("getById: пользователь не найден -> EntityNotFoundException")
    void getById_userNotFound_throwsEntityNotFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getById(99L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Пользователь не найден: id=99");
    }

    @Test
    @DisplayName("getUsers: с непустым username вызывает findByUsernameContainingIgnoreCase и маппит в DTO")
    void getUsers_withUsernameFilter() {
        Pageable pageable = PageRequest.of(0, 10);

        User user = new User();
        user.setId(1L);
        user.setUsername("johnny");
        user.setEmail("johnny@example.com");
        user.setRole(Role.ROLE_USER);

        Page<User> page = new PageImpl<>(List.of(user), pageable, 1);

        when(userRepository.findByUsernameContainingIgnoreCase("john", pageable))
                .thenReturn(page);

        Page<UserResponseDto> result = userService.getUsers("john", pageable);

        assertThat(result.getTotalElements()).isEqualTo(1);
        UserResponseDto dto = result.getContent().get(0);
        assertThat(dto.getUsername()).isEqualTo("johnny");
        assertThat(dto.getEmail()).isEqualTo("johnny@example.com");
    }

    @Test
    @DisplayName("getUsers: без username или с пустым -> использует findAll(pageable)")
    void getUsers_withoutUsername_usesFindAll() {
        Pageable pageable = PageRequest.of(0, 5);

        User user1 = new User();
        user1.setId(1L);
        user1.setUsername("u1");
        user1.setRole(Role.ROLE_USER);

        User user2 = new User();
        user2.setId(2L);
        user2.setUsername("u2");
        user2.setRole(Role.ROLE_ADMIN);

        Page<User> page = new PageImpl<>(List.of(user1, user2), pageable, 2);

        when(userRepository.findAll(pageable)).thenReturn(page);

        Page<UserResponseDto> result1 = userService.getUsers(null, pageable);
        Page<UserResponseDto> result2 = userService.getUsers("   ", pageable);

        assertThat(result1.getTotalElements()).isEqualTo(2);
        assertThat(result2.getTotalElements()).isEqualTo(2);
        assertThat(result1.getContent())
                .extracting(UserResponseDto::getUsername)
                .containsExactly("u1", "u2");
    }

    @Test
    @DisplayName("updateUser: обновляет username и роль, если заданы и username не занят")
    void updateUser_success_updateFields() {
        Long id = 1L;

        User existing = new User();
        existing.setId(id);
        existing.setUsername("old");
        existing.setRole(Role.ROLE_USER);

        when(userRepository.findById(id)).thenReturn(Optional.of(existing));
        when(userRepository.existsByUsername("new_name")).thenReturn(false);

        User saved = new User();
        saved.setId(id);
        saved.setUsername("new_name");
        saved.setRole(Role.ROLE_ADMIN);

        when(userRepository.save(any(User.class))).thenReturn(saved);

        UpdateUserRequest request = UpdateUserRequest.builder()
                .username("new_name")
                .role(Role.ROLE_ADMIN)
                .build();

        UserResponseDto dto = userService.updateUser(id, request);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User toSave = captor.getValue();

        assertThat(toSave.getUsername()).isEqualTo("new_name");
        assertThat(toSave.getRole()).isEqualTo(Role.ROLE_ADMIN);

        assertThat(dto.getUsername()).isEqualTo("new_name");
        assertThat(dto.getRole()).isEqualTo(Role.ROLE_ADMIN);
    }

    @Test
    @DisplayName("updateUser: попытка сменить username на уже занятый -> IllegalArgumentException")
    void updateUser_usernameAlreadyExists_throwsIllegalArgument() {
        Long id = 1L;

        User existing = new User();
        existing.setId(id);
        existing.setUsername("old");

        when(userRepository.findById(id)).thenReturn(Optional.of(existing));
        when(userRepository.existsByUsername("taken")).thenReturn(true);

        UpdateUserRequest request = UpdateUserRequest.builder()
                .username("taken")
                .build();

        assertThatThrownBy(() -> userService.updateUser(id, request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Username уже используется");

        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("updateUser: если username не меняется, existsByUsername не вызывается")
    void updateUser_sameUsername_doesNotCheckExists() {
        Long id = 1L;

        User existing = new User();
        existing.setId(id);
        existing.setUsername("same");
        existing.setRole(Role.ROLE_USER);

        when(userRepository.findById(id)).thenReturn(Optional.of(existing));

        User saved = new User();
        saved.setId(id);
        saved.setUsername("same");
        saved.setRole(Role.ROLE_ADMIN);

        when(userRepository.save(any(User.class))).thenReturn(saved);

        UpdateUserRequest request = UpdateUserRequest.builder()
                .username("same")
                .role(Role.ROLE_ADMIN)
                .build();

        UserResponseDto dto = userService.updateUser(id, request);

        verify(userRepository, never()).existsByUsername(anyString());
        assertThat(dto.getRole()).isEqualTo(Role.ROLE_ADMIN);
    }

    @Test
    @DisplayName("updateUser: пользователь не найден -> EntityNotFoundException")
    void updateUser_userNotFound_throwsEntityNotFound() {
        when(userRepository.findById(42L)).thenReturn(Optional.empty());

        UpdateUserRequest request = UpdateUserRequest.builder()
                .username("any")
                .build();

        assertThatThrownBy(() -> userService.updateUser(42L, request))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Пользователь не найден: id=42");
    }

    @Test
    @DisplayName("deleteUser: удаляет найденного пользователя")
    void deleteUser_success() {
        Long id = 3L;

        User existing = new User();
        existing.setId(id);
        existing.setUsername("to_delete");

        when(userRepository.findById(id)).thenReturn(Optional.of(existing));

        userService.deleteUser(id);

        verify(userRepository).delete(existing);
    }

    @Test
    @DisplayName("deleteUser: пользователь не найден -> EntityNotFoundException")
    void deleteUser_userNotFound_throwsEntityNotFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.deleteUser(99L))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessage("Пользователь не найден: id=99");

        verify(userRepository, never()).delete(any());
    }
}