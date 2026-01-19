package com.example.bankcards.controller;

import com.example.bankcards.dto.CreateUserRequest;
import com.example.bankcards.dto.UpdateUserRequest;
import com.example.bankcards.dto.UserResponseDto;
import com.example.bankcards.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/users")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Users", description = "Управление пользователями (ADMIN)")
public class AdminUserController {

    private final UserService userService;

    @Operation(
            summary = "Создать пользователя",
            description = "Создаёт нового пользователя с указанными данными"
    )
    @PostMapping
    public ResponseEntity<UserResponseDto> createUser(
            @RequestBody @Valid CreateUserRequest request
    ) {
        UserResponseDto created = userService.createUserByAdmin(request);
        return ResponseEntity.status(201).body(created);
    }

    @Operation(
            summary = "Получить пользователя по ID",
            description = "Возвращает информацию о пользователе по его идентификатору"
    )
    @GetMapping("/{id}")
    public ResponseEntity<UserResponseDto> getUserById(
            @Parameter(description = "Идентификатор пользователя", example = "1")
            @PathVariable Long id
    ) {
        UserResponseDto user = userService.getById(id);
        return ResponseEntity.ok(user);
    }

    @Operation(
            summary = "Получить список пользователей",
            description = "Возвращает страницу пользователей с опциональной фильтрацией по username"
    )
    @GetMapping
    public ResponseEntity<Page<UserResponseDto>> getUsers(
            @Parameter(description = "Фильтр по username")
            @RequestParam(required = false) String username,
            @Parameter(description = "Номер страницы (0..N)")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Размер страницы")
            @RequestParam(defaultValue = "20") int size
    ) {
        Page<UserResponseDto> result = userService.getUsers(username, PageRequest.of(page, size));
        return ResponseEntity.ok(result);
    }

    @Operation(
            summary = "Обновить данные пользователя",
            description = "Обновляет данные пользователя по идентификатору"
    )
    @PutMapping("/{id}")
    public ResponseEntity<UserResponseDto> updateUser(
            @Parameter(description = "Идентификатор пользователя", example = "1")
            @PathVariable Long id,
            @RequestBody @Valid UpdateUserRequest request
    ) {
        UserResponseDto updated = userService.updateUser(id, request);
        return ResponseEntity.ok(updated);
    }

    @Operation(
            summary = "Удалить пользователя",
            description = "Безвозвратно удаляет пользователя по идентификатору"
    )
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUser(
            @Parameter(description = "Идентификатор пользователя", example = "1")
            @PathVariable Long id
    ) {
        userService.deleteUser(id);
        return ResponseEntity.noContent().build();
    }
}
