package com.example.bankcards.dto;

import com.example.bankcards.entity.Role;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class UserResponseDto {

    private Long id;

    private String username;

    private String email;

    private Role role;

    private boolean enabled;
}
