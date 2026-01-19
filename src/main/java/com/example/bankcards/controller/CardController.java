package com.example.bankcards.controller;

import com.example.bankcards.dto.CardResponseDto;
import com.example.bankcards.dto.TransferRequestDto;
import com.example.bankcards.entity.CardStatus;
import com.example.bankcards.service.CardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cards")
@RequiredArgsConstructor
@Tag(name = "Cards", description = "Операции с картами пользователя")
@SecurityRequirement(name = "bearer-jwt")
public class CardController {

    private final CardService cardService;

    @Operation(
            summary = "Получить свои карты с пагинацией и фильтрацией",
            description = "Возвращает список карт текущего пользователя с возможностью фильтрации по статусу и пагинации"
    )
    @GetMapping
    public ResponseEntity<Page<CardResponseDto>> getMyCards(
            @Parameter(hidden = true)
            @AuthenticationPrincipal UserDetails userDetails,
            @Parameter(description = "Фильтр по статусу карты")
            @RequestParam(required = false) CardStatus status,
            @Parameter(description = "Номер страницы (0..N)")
            @RequestParam(defaultValue = "0") int page,
            @Parameter(description = "Размер страницы")
            @RequestParam(defaultValue = "20") int size
    ) {
        Page<CardResponseDto> result = cardService.getUserCards(
                userDetails.getUsername(),
                status,
                PageRequest.of(page, size)
        );
        return ResponseEntity.ok(result);
    }

    @Operation(
            summary = "Получить свою карту по ID",
            description = "Возвращает данные конкретной карты текущего пользователя по её идентификатору"
    )
    @GetMapping("/{id}")
    public ResponseEntity<CardResponseDto> getMyCardById(
            @Parameter(hidden = true)
            @AuthenticationPrincipal UserDetails userDetails,
            @Parameter(description = "Идентификатор карты", example = "1")
            @PathVariable Long id
    ) {
        CardResponseDto card = cardService.getUserCardById(userDetails.getUsername(), id);
        return ResponseEntity.ok(card);
    }

    @Operation(
            summary = "Перевод между своими картами",
            description = "Выполняет перевод средств между картами, принадлежащими текущему пользователю"
    )
    @PostMapping("/transfer")
    public ResponseEntity<Void> transferBetweenOwnCards(
            @Parameter(hidden = true)
            @AuthenticationPrincipal UserDetails userDetails,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Данные перевода между своими картами",
                    required = true,
                    content = @Content(schema = @Schema(implementation = TransferRequestDto.class))
            )
            @RequestBody @Valid TransferRequestDto request
    ) {
        cardService.transferBetweenOwnCards(userDetails.getUsername(), request);
        return ResponseEntity.ok().build();
    }

    @Operation(
            summary = "Запрос на блокировку карты",
            description = "Отправляет запрос на блокировку карты текущего пользователя"
    )
    @PostMapping("/{id}/block-request")
    public ResponseEntity<Void> requestBlock(
            @Parameter(hidden = true)
            @AuthenticationPrincipal UserDetails userDetails,
            @Parameter(description = "Идентификатор карты", example = "1")
            @PathVariable Long id
    ) {
        cardService.requestBlock(id, userDetails.getUsername());
        return ResponseEntity.accepted().build();
    }
}
