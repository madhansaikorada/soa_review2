package com.klu.service;

import com.klu.dto.LoginRequest;
import com.klu.dto.LoginResponse;
import com.klu.dto.RegisterRequest;
import com.klu.dto.TokenValidationResponse;
import com.klu.entity.User;

public interface AuthService {

    User register(RegisterRequest request);

    LoginResponse login(LoginRequest request);

    TokenValidationResponse validateToken(String token);

    User getUserByUsername(String username);
}
