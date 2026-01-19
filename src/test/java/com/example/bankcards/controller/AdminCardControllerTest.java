package com.example.bankcards.controller;

import com.example.bankcards.TestAdminSecurityConfig;
import com.example.bankcards.dto.AdminCardFilter;
import com.example.bankcards.dto.CardResponseDto;
import com.example.bankcards.dto.CreateCardRequest;
import com.example.bankcards.entity.CardStatus;
import com.example.bankcards.service.CardService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AdminCardController.class)
@Import(TestAdminSecurityConfig.class)
class AdminCardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private CardService cardService;

    @Autowired
    private ObjectMapper objectMapper;

    private static final String BASE_URL = "/api/admin/cards";

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Создание карты: 201 и корректное тело ответа")
    void createCard_success() throws Exception {
        CreateCardRequest request = CreateCardRequest.builder()
                .cardNumber("1234567812345678")
                .ownerUsername("john_doe")
                .expiration("12/2030")
                .initialBalance(new BigDecimal("1000.00"))
                .build();

        CardResponseDto responseDto = CardResponseDto.builder()
                .id(1L)
                .maskedNumber("1234 **** **** 5678")
                .ownerUsername("john_doe")
                .expirationDate(LocalDate.of(2030, 12, 31))
                .status(CardStatus.ACTIVE)
                .balance(new BigDecimal("1000.00"))
                .build();

        given(cardService.createCardForUser(any(CreateCardRequest.class)))
                .willReturn(responseDto);

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.maskedNumber").value("1234 **** **** 5678"))
                .andExpect(jsonPath("$.ownerUsername").value("john_doe"))
                .andExpect(jsonPath("$.expirationDate").value("2030-12-31"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.balance").value(1000.00));

        ArgumentCaptor<CreateCardRequest> captor = ArgumentCaptor.forClass(CreateCardRequest.class);
        verify(cardService).createCardForUser(captor.capture());
        CreateCardRequest passed = captor.getValue();
        assertThat(passed.getCardNumber()).isEqualTo(request.getCardNumber());
        assertThat(passed.getOwnerUsername()).isEqualTo(request.getOwnerUsername());
        assertThat(passed.getExpiration()).isEqualTo(request.getExpiration());
        assertThat(passed.getInitialBalance()).isEqualByComparingTo(request.getInitialBalance());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Валидация: некорректный номер карты -> 400")
    void createCard_invalidCardNumber_returns400() throws Exception {
        CreateCardRequest request = CreateCardRequest.builder()
                .cardNumber("123")
                .ownerUsername("john_doe")
                .expiration("12/2030")
                .initialBalance(new BigDecimal("100.00"))
                .build();

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Валидация: отрицательный initialBalance -> 400")
    void createCard_negativeBalance_returns400() throws Exception {
        CreateCardRequest request = CreateCardRequest.builder()
                .cardNumber("1234567812345678")
                .ownerUsername("john_doe")
                .expiration("12/2030")
                .initialBalance(new BigDecimal("-1.00"))
                .build();

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Возвращает страницу карт с page=0,size=20 по умолчанию")
    void getAllCards_defaultPaging() throws Exception {
        CardResponseDto card = CardResponseDto.builder()
                .id(1L)
                .maskedNumber("1234 **** **** 5678")
                .ownerUsername("john_doe")
                .expirationDate(LocalDate.of(2030, 12, 31))
                .status(CardStatus.ACTIVE)
                .balance(new BigDecimal("1000.00"))
                .build();

        Page<CardResponseDto> page = new PageImpl<>(List.of(card));
        given(cardService.getAllCards(any(AdminCardFilter.class), any(PageRequest.class)))
                .willReturn(page);

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.content[0].id").value(1L))
                .andExpect(jsonPath("$.content[0].maskedNumber").value("1234 **** **** 5678"))
                .andExpect(jsonPath("$.content[0].ownerUsername").value("john_doe"))
                .andExpect(jsonPath("$.content[0].expirationDate").value("2030-12-31"))
                .andExpect(jsonPath("$.content[0].status").value("ACTIVE"))
                .andExpect(jsonPath("$.content[0].balance").value(1000.00));

        ArgumentCaptor<PageRequest> prCaptor = ArgumentCaptor.forClass(PageRequest.class);
        verify(cardService, atLeastOnce()).getAllCards(any(AdminCardFilter.class), prCaptor.capture());
        PageRequest pr = prCaptor.getValue();
        assertThat(pr.getPageNumber()).isEqualTo(0);
        assertThat(pr.getPageSize()).isEqualTo(20);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Учитывает переданные page и size")
    void getAllCards_customPaging() throws Exception {
        Page<CardResponseDto> page = Page.empty();
        given(cardService.getAllCards(any(AdminCardFilter.class), any(PageRequest.class)))
                .willReturn(page);

        int pageParam = 2;
        int sizeParam = 5;

        mockMvc.perform(get(BASE_URL)
                        .param("page", String.valueOf(pageParam))
                        .param("size", String.valueOf(sizeParam)))
                .andExpect(status().isOk());

        ArgumentCaptor<PageRequest> prCaptor = ArgumentCaptor.forClass(PageRequest.class);
        verify(cardService).getAllCards(any(AdminCardFilter.class), prCaptor.capture());
        PageRequest pr = prCaptor.getValue();
        assertThat(pr.getPageNumber()).isEqualTo(pageParam);
        assertThat(pr.getPageSize()).isEqualTo(sizeParam);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Возвращает карту по ID с кодом 200")
    void getCardById_success() throws Exception {
        long id = 1L;
        CardResponseDto card = CardResponseDto.builder()
                .id(id)
                .maskedNumber("1234 **** **** 5678")
                .ownerUsername("john_doe")
                .expirationDate(LocalDate.of(2030, 12, 31))
                .status(CardStatus.ACTIVE)
                .balance(new BigDecimal("1000.00"))
                .build();

        given(cardService.getCardByIdForAdmin(id)).willReturn(card);

        mockMvc.perform(get(BASE_URL + "/{id}", id))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.maskedNumber").value("1234 **** **** 5678"))
                .andExpect(jsonPath("$.ownerUsername").value("john_doe"))
                .andExpect(jsonPath("$.expirationDate").value("2030-12-31"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.balance").value(1000.00));

        verify(cardService).getCardByIdForAdmin(id);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Блокирует карту и возвращает 204")
    void blockCard_success() throws Exception {
        long id = 1L;

        mockMvc.perform(patch(BASE_URL + "/{id}/block", id))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(cardService).blockCard(id);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Активирует карту и возвращает 204")
    void activateCard_success() throws Exception {
        long id = 1L;

        mockMvc.perform(patch(BASE_URL + "/{id}/activate", id))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(cardService).activateCard(id);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Удаляет карту и возвращает 204")
    void deleteCard_success() throws Exception {
        long id = 1L;

        mockMvc.perform(delete(BASE_URL + "/{id}", id))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(cardService).deleteCard(id);
    }

    @Test
    @DisplayName("Неавторизованный пользователь -> 401")
    void unauthorized_shouldReturn401() throws Exception {
        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "USER")
    @DisplayName("Пользователь без роли ADMIN -> 403")
    void forbiddenForNonAdmin() throws Exception {
        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isForbidden());
    }
}
