package com.example.bankcards.service;

import com.example.bankcards.dto.CreateUserRequest;
import com.example.bankcards.dto.UpdateUserRequest;
import com.example.bankcards.dto.UserResponseDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface UserService {

    UserResponseDto createUserByAdmin(CreateUserRequest request);

    UserResponseDto getById(Long id);

    Page<UserResponseDto> getUsers(String username, Pageable pageable);

    UserResponseDto updateUser(Long id, UpdateUserRequest request);

    void deleteUser(Long id);
}
