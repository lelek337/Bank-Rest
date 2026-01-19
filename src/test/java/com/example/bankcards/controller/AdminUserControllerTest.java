package com.example.bankcards.controller;

import com.example.bankcards.TestAdminSecurityConfig;
import com.example.bankcards.dto.CreateUserRequest;
import com.example.bankcards.dto.UpdateUserRequest;
import com.example.bankcards.dto.UserResponseDto;
import com.example.bankcards.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AdminUserController.class)
@Import(TestAdminSecurityConfig.class)
class AdminUserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserService userService;

    @Autowired
    private ObjectMapper objectMapper;

    private static final String BASE_URL = "/api/admin/users";

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Создание пользователя: 201 и корректное тело ответа")
    void createUser_success() throws Exception {
        CreateUserRequest request = CreateUserRequest.builder()
                .username("john_doe")
                .password("password123")
                .email("john@example.com")
                .build();

        UserResponseDto responseDto = UserResponseDto.builder()
                .id(1L)
                .username("john_doe")
                .email("john@example.com")
                .build();

        given(userService.createUserByAdmin(any(CreateUserRequest.class)))
                .willReturn(responseDto);

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(1L))
                .andExpect(jsonPath("$.username").value("john_doe"))
                .andExpect(jsonPath("$.email").value("john@example.com"));

        ArgumentCaptor<CreateUserRequest> captor = ArgumentCaptor.forClass(CreateUserRequest.class);
        verify(userService).createUserByAdmin(captor.capture());
        CreateUserRequest passed = captor.getValue();
        assertThat(passed.getUsername()).isEqualTo(request.getUsername());
        assertThat(passed.getEmail()).isEqualTo(request.getEmail());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("createUser: некорректный email -> 400")
    void createUser_invalidEmail_returns400() throws Exception {
        CreateUserRequest request = CreateUserRequest.builder()
                .username("john_doe")
                .password("password123")
                .email("not-an-email")
                .build();

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("createUser: пустой username -> 400")
    void createUser_blankUsername_returns400() throws Exception {
        CreateUserRequest request = CreateUserRequest.builder()
                .username("")
                .password("password123")
                .email("john@example.com")
                .build();

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Возвращает пользователя по ID с кодом 200")
    void getUserById_success() throws Exception {
        long id = 1L;
        UserResponseDto user = UserResponseDto.builder()
                .id(id)
                .username("john_doe")
                .email("john@example.com")
                .build();

        given(userService.getById(id)).willReturn(user);

        mockMvc.perform(get(BASE_URL + "/{id}", id))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.username").value("john_doe"))
                .andExpect(jsonPath("$.email").value("john@example.com"));

        verify(userService).getById(id);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("getUsers: дефолтные page=0, size=20")
    void getUsers_defaultPaging() throws Exception {
        given(userService.getUsers(any(), any(PageRequest.class)))
                .willReturn(Page.empty());

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk());

        ArgumentCaptor<PageRequest> prCaptor = ArgumentCaptor.forClass(PageRequest.class);

        verify(userService).getUsers(any(), prCaptor.capture());

        PageRequest pr = prCaptor.getValue();
        assertThat(pr.getPageNumber()).isEqualTo(0);
        assertThat(pr.getPageSize()).isEqualTo(20);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("getUserById: пользователь не найден -> 404")
    void getUserById_notFound_returns404() throws Exception {
        long id = 1L;

        given(userService.getById(id))
                .willThrow(new EntityNotFoundException(String.valueOf(id)));

        mockMvc.perform(get(BASE_URL + "/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Учитывает переданные username, page и size")
    void getUsers_withParams() throws Exception {
        Page<UserResponseDto> page = Page.empty();
        given(userService.getUsers(any(String.class), any(PageRequest.class)))
                .willReturn(page);

        String username = "john";
        int pageParam = 2;
        int sizeParam = 5;

        mockMvc.perform(get(BASE_URL)
                        .param("username", username)
                        .param("page", String.valueOf(pageParam))
                        .param("size", String.valueOf(sizeParam)))
                .andExpect(status().isOk());

        ArgumentCaptor<String> usernameCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<PageRequest> prCaptor = ArgumentCaptor.forClass(PageRequest.class);

        verify(userService, atLeastOnce()).getUsers(usernameCaptor.capture(), prCaptor.capture());

        String capturedUsername = usernameCaptor.getValue();
        PageRequest pr = prCaptor.getValue();

        assertThat(capturedUsername).isEqualTo(username);
        assertThat(pr.getPageNumber()).isEqualTo(pageParam);
        assertThat(pr.getPageSize()).isEqualTo(sizeParam);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Обновляет пользователя и возвращает 200")
    void updateUser_success() throws Exception {
        long id = 1L;

        UpdateUserRequest request = UpdateUserRequest.builder()
                .username("john_updated")
                .email("john_updated@example.com")
                .build();

        UserResponseDto updated = UserResponseDto.builder()
                .id(id)
                .username("john_updated")
                .email("john_updated@example.com")
                .build();

        given(userService.updateUser(any(Long.class), any(UpdateUserRequest.class)))
                .willReturn(updated);

        mockMvc.perform(put(BASE_URL + "/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.username").value("john_updated"))
                .andExpect(jsonPath("$.email").value("john_updated@example.com"));

        ArgumentCaptor<Long> idCaptor = ArgumentCaptor.forClass(Long.class);
        ArgumentCaptor<UpdateUserRequest> reqCaptor = ArgumentCaptor.forClass(UpdateUserRequest.class);

        verify(userService).updateUser(idCaptor.capture(), reqCaptor.capture());

        assertThat(idCaptor.getValue()).isEqualTo(id);
        assertThat(reqCaptor.getValue().getUsername()).isEqualTo(request.getUsername());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("updateUser: некорректный email -> 400")
    void updateUser_invalidEmail_returns400() throws Exception {
        long id = 1L;

        UpdateUserRequest request = UpdateUserRequest.builder()
                .username("john_updated")
                .email("bad-email")
                .build();

        mockMvc.perform(put(BASE_URL + "/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Удаляет пользователя и возвращает 204")
    void deleteUser_success() throws Exception {
        long id = 1L;

        mockMvc.perform(delete(BASE_URL + "/{id}", id))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(userService).deleteUser(id);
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

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("ADMIN имеет доступ -> 200")
    void adminHasAccess() throws Exception {
        given(userService.getUsers(any(String.class), any(PageRequest.class)))
                .willReturn(Page.empty());

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk());
    }
}
