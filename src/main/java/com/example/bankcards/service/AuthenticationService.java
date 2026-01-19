package com.example.bankcards.service;

import com.example.bankcards.dto.AuthRequest;
import com.example.bankcards.dto.AuthResponse;
import com.example.bankcards.dto.RegisterUserRequest;

public interface AuthenticationService {

    AuthResponse login(AuthRequest request);

    AuthResponse registerUser(RegisterUserRequest request);
}
