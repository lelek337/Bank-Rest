package com.example.bankcards.controller;

import com.example.bankcards.dto.AdminCardFilter;
import com.example.bankcards.dto.CardResponseDto;
import com.example.bankcards.dto.CreateCardRequest;
import com.example.bankcards.service.CardService;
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
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/admin/cards")
@PreAuthorize("hasRole('ADMIN')")
@Tag(name = "Admin Cards", description = "Администрирование карт")
public class AdminCardController {

    private final CardService cardService;

    @Operation(
            summary = "Создать карту пользователю",
            description = "Создаёт новую банковскую карту и привязывает её к пользователю по ownerId"
    )
    @PostMapping
    public ResponseEntity<CardResponseDto> createCard(
            @RequestBody @Valid CreateCardRequest request
    ) {
        CardResponseDto created = cardService.createCardForUser(request);
        return ResponseEntity.status(201).body(created);
    }

    @Operation(
            summary = "Получить все карты (ADMIN)",
            description = "Возвращает список карт с фильтрацией по владельцу и статусу, а также с пагинацией"
    )
    @GetMapping
    public ResponseEntity<Page<CardResponseDto>> getAllCards(
            @Parameter(description = "Фильтр по владельцу и статусу")
            AdminCardFilter filter,
            @Parameter(description = "Номер страницы (0..N)")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Размер страницы")
            @RequestParam(defaultValue = "20") int size
    ) {
        Page<CardResponseDto> result = cardService.getAllCards(filter, PageRequest.of(page, size));
        return ResponseEntity.ok(result);
    }

    @Operation(
            summary = "Получить карту по ID",
            description = "Возвращает данные карты по её идентификатору"
    )
    @GetMapping("{id}")
    public ResponseEntity<CardResponseDto> getCardById(
            @Parameter(description = "Идентификатор карты", example = "1")
            @PathVariable Long id
    ) {
        CardResponseDto card = cardService.getCardByIdForAdmin(id);
        return ResponseEntity.ok(card);
    }

    @Operation(
            summary = "Заблокировать карту",
            description = "Переводит карту в статус BLOCKED"
    )
    @PatchMapping("/{id}/block")
    public ResponseEntity<Void> blockCard(
            @Parameter(description = "Идентификатор карты", example = "1")
            @PathVariable Long id
    ) {
        cardService.blockCard(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "Активировать карту",
            description = "Переводит карту в статус ACTIVE"
    )
    @PatchMapping("/{id}/activate")
    public ResponseEntity<Void> activateCard(
            @Parameter(description = "Идентификатор карты", example = "1")
            @PathVariable Long id
    ) {
        cardService.activateCard(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(
            summary = "Удалить карту",
            description = "Безвозвратно удаляет карту по идентификатору"
    )
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCard(
            @Parameter(description = "Идентификатор карты", example = "1")
            @PathVariable Long id
    ) {
        cardService.deleteCard(id);
        return ResponseEntity.noContent().build();
    }
}
