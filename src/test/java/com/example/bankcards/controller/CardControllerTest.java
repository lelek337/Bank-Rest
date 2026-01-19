package com.example.bankcards.controller;

import com.example.bankcards.TestCardSecurityConfig;
import com.example.bankcards.dto.CardResponseDto;
import com.example.bankcards.dto.TransferRequestDto;
import com.example.bankcards.entity.CardStatus;
import com.example.bankcards.exception.GlobalExceptionHandler;
import com.example.bankcards.service.CardService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = CardController.class)
@ContextConfiguration(classes = {
        CardController.class,
        TestCardSecurityConfig.class,
        GlobalExceptionHandler.class
})
class CardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CardService cardService;

    @Autowired
    private ObjectMapper objectMapper;

    private static final String BASE_URL = "/api/cards";

    private UserDetails testUser() {
        return User.withUsername("john_doe")
                .password("password")
                .roles("USER")
                .build();
    }

    @Test
    @DisplayName("Возвращает страницы карт текущего пользователя (без фильтра)")
    void getMyCards_success_defaultPaging() throws Exception {
        CardResponseDto card = CardResponseDto.builder()
                .id(1L)
                .maskedNumber("1111 **** **** 4444")
                .ownerUsername("john_doe")
                .expirationDate(LocalDate.of(2030, 12, 31))
                .status(CardStatus.ACTIVE)
                .balance(new BigDecimal("1000.50"))
                .build();

        Page<CardResponseDto> page = new PageImpl<>(
                List.of(card),
                PageRequest.of(0, 20),
                1
        );

        given(cardService.getUserCards(eq("john_doe"), isNull(), any(PageRequest.class)))
                .willReturn(page);

        mockMvc.perform(get(BASE_URL)
                        .with(user(testUser())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(1L))
                .andExpect(jsonPath("$.content[0].maskedNumber").value("1111 **** **** 4444"))
                .andExpect(jsonPath("$.content[0].ownerUsername").value("john_doe"))
                .andExpect(jsonPath("$.content[0].expirationDate").value("2030-12-31"))
                .andExpect(jsonPath("$.content[0].status").value("ACTIVE"))
                .andExpect(jsonPath("$.content[0].balance").value(1000.50))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.number").value(0));
    }

    @Test
    @DisplayName("Фильтрация по статусу и кастомные page/size")
    void getMyCards_withStatusAndPaging() throws Exception {
        given(cardService.getUserCards(eq("john_doe"), eq(CardStatus.BLOCKED), any(PageRequest.class)))
                .willReturn(Page.empty());

        mockMvc.perform(get(BASE_URL)
                        .with(user(testUser()))
                        .param("status", "BLOCKED")
                        .param("page", "2")
                        .param("size", "5"))
                .andExpect(status().isOk());

        ArgumentCaptor<PageRequest> prCaptor = ArgumentCaptor.forClass(PageRequest.class);
        verify(cardService).getUserCards(eq("john_doe"), eq(CardStatus.BLOCKED), prCaptor.capture());
        PageRequest pr = prCaptor.getValue();
        assertThat(pr.getPageNumber()).isEqualTo(2);
        assertThat(pr.getPageSize()).isEqualTo(5);
    }

    @Test
    @DisplayName("Неавторизованный запрос -> 401")
    void getMyCards_unauthorized() throws Exception {
        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Успешное получение своей карты по id")
    void getMyCardById_success() throws Exception {
        long id = 1L;
        CardResponseDto card = CardResponseDto.builder()
                .id(id)
                .maskedNumber("1111 **** **** 4444")
                .ownerUsername("john_doe")
                .expirationDate(LocalDate.of(2030, 12, 31))
                .status(CardStatus.ACTIVE)
                .balance(new BigDecimal("500.00"))
                .build();

        given(cardService.getUserCardById("john_doe", id)).willReturn(card);

        mockMvc.perform(get(BASE_URL + "/{id}", id)
                        .with(user(testUser())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.maskedNumber").value("1111 **** **** 4444"))
                .andExpect(jsonPath("$.ownerUsername").value("john_doe"))
                .andExpect(jsonPath("$.expirationDate").value("2030-12-31"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.balance").value(500.00));
    }

    @Test
    @DisplayName("Карта не найдена или не принадлежит пользователю -> 404 + Entity not found")
    void getMyCardById_notFound() throws Exception {
        long id = 999L;

        given(cardService.getUserCardById("john_doe", id))
                .willThrow(new EntityNotFoundException("Card not found"));

        mockMvc.perform(get(BASE_URL + "/{id}", id)
                        .with(user(testUser())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Entity not found"))
                .andExpect(jsonPath("$.message").value("Card not found"))
                .andExpect(jsonPath("$.path").value("/api/cards/" + id));
    }

    @Test
    @DisplayName("Успешный перевод между своими картами -> 200 без тела")
    void transfer_success() throws Exception {
        TransferRequestDto request = new TransferRequestDto();
        request.setFromCardId(1L);
        request.setToCardId(2L);
        request.setAmount(new BigDecimal("100.50"));

        mockMvc.perform(post(BASE_URL + "/transfer")
                        .with(user(testUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(content().string(""));

        verify(cardService).transferBetweenOwnCards(eq("john_doe"), any(TransferRequestDto.class));
    }

    @Test
    @DisplayName("Невалидный запрос: null поля и сумма <= 0 -> 400 / Validation failed")
    void transfer_validationError() throws Exception {
        TransferRequestDto request = new TransferRequestDto();
        request.setFromCardId(null);
        request.setToCardId(null);
        request.setAmount(new BigDecimal("0.00"));

        mockMvc.perform(post(BASE_URL + "/transfer")
                        .with(user(testUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Validation failed"))
                .andExpect(jsonPath("$.path").value("/api/cards/transfer"));
    }

    @Test
    @DisplayName("Перевод невозможен по бизнес‑логике -> 400 / Validation failed")
    void transfer_illegalArgument() throws Exception {
        TransferRequestDto request = new TransferRequestDto();
        request.setFromCardId(1L);
        request.setToCardId(2L);
        request.setAmount(new BigDecimal("10.00"));

        willThrow(new IllegalArgumentException("Transfer not allowed"))
                .given(cardService).transferBetweenOwnCards(eq("john_doe"), any(TransferRequestDto.class));

        mockMvc.perform(post(BASE_URL + "/transfer")
                        .with(user(testUser()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Validation failed"))
                .andExpect(jsonPath("$.message").value("Transfer not allowed"))
                .andExpect(jsonPath("$.path").value("/api/cards/transfer"));
    }

    @Test
    @DisplayName("Успешный запрос на блокировку -> 202 без тела")
    void requestBlock_success() throws Exception {
        long id = 1L;

        mockMvc.perform(post(BASE_URL + "/{id}/block-request", id)
                        .with(user(testUser())))
                .andExpect(status().isAccepted())
                .andExpect(content().string(""));

        verify(cardService).requestBlock(id, "john_doe");
    }

    @Test
    @DisplayName("Карта не найдена или не принадлежит пользователю -> 404 / Entity not found")
    void requestBlock_notFound() throws Exception {
        long id = 999L;

        willThrow(new EntityNotFoundException("Card not found"))
                .given(cardService).requestBlock(id, "john_doe");

        mockMvc.perform(post(BASE_URL + "/{id}/block-request", id)
                        .with(user(testUser())))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Entity not found"))
                .andExpect(jsonPath("$.message").value("Card not found"))
                .andExpect(jsonPath("$.path").value("/api/cards/" + id + "/block-request"));
    }

    @Test
    @DisplayName("Неавторизованный запрос -> 401")
    void requestBlock_unauthorized() throws Exception {
        mockMvc.perform(post(BASE_URL + "/{id}/block-request", 1L))
                .andExpect(status().isUnauthorized());
    }
}