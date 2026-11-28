package com.klu.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.klu.dto.LoginRequest;
import com.klu.dto.LoginResponse;
import com.klu.dto.RegisterRequest;
import com.klu.dto.TokenValidationResponse;
import com.klu.entity.User;
import com.klu.exception.InvalidCredentialsException;
import com.klu.exception.UserAlreadyExistsException;
import com.klu.repository.UserRepository;
import com.klu.security.JwtService;

@Service
public class AuthServiceImpl implements AuthService {

    private static final Logger logger = LoggerFactory.getLogger(AuthServiceImpl.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthServiceImpl(UserRepository userRepository,
                           PasswordEncoder passwordEncoder,
                           JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Override
    @Transactional
    public User register(RegisterRequest request) {
        if (request.getUsername() == null || request.getUsername().trim().isEmpty()) {
            throw new IllegalArgumentException("Username cannot be blank");
        }
        if (request.getPassword() == null || request.getPassword().length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters long");
        }

        String username = request.getUsername().trim();
        if (userRepository.existsByUsername(username)) {
            logger.warn("Registration rejected: username '{}' already exists", username);
            throw new UserAlreadyExistsException("Username '" + username + "' is already registered");
        }

        if (request.getEmail() != null && !request.getEmail().trim().isEmpty()) {
            String email = request.getEmail().trim();
            if (userRepository.existsByEmail(email)) {
                logger.warn("Registration rejected: email '{}' already in use", email);
                throw new UserAlreadyExistsException("Email '" + email + "' is already registered");
            }
        }

        String role = (request.getRole() == null || request.getRole().trim().isEmpty())
                ? "USER"
                : request.getRole().trim().toUpperCase();

        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setEmail(request.getEmail() != null ? request.getEmail().trim() : null);
        user.setRole(role);

        User savedUser = userRepository.save(user);
        logger.info("Successfully registered user: '{}' with role '{}'", savedUser.getUsername(), savedUser.getRole());

        // Clear password hash before returning
        savedUser.setPassword(null);
        return savedUser;
    }

    @Override
    public LoginResponse login(LoginRequest request) {
        if (request.getUsername() == null || request.getUsername().trim().isEmpty() ||
            request.getPassword() == null || request.getPassword().trim().isEmpty()) {
            throw new InvalidCredentialsException("Username and password are required");
        }

        String username = request.getUsername().trim();
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> {
                    logger.warn("Login failed: User '{}' not found", username);
                    return new InvalidCredentialsException("Invalid username or password");
                });

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            logger.warn("Login failed: Password mismatch for user '{}'", username);
            throw new InvalidCredentialsException("Invalid username or password");
        }

        String token = jwtService.generateToken(user.getUsername(), user.getRole());
        logger.info("User '{}' successfully authenticated", user.getUsername());

        return new LoginResponse(token, "Bearer", user.getUsername(), user.getRole(), jwtService.getExpirationTime());
    }

    @Override
    public TokenValidationResponse validateToken(String token) {
        if (token == null || token.trim().isEmpty()) {
            return new TokenValidationResponse(false, null, null, "Token cannot be empty");
        }

        if (token.startsWith("Bearer ")) {
            token = token.substring(7);
        }

        try {
            if (jwtService.isTokenValid(token)) {
                String username = jwtService.extractUsername(token);
                String role = jwtService.extractRole(token);
                return new TokenValidationResponse(true, username, role, "Token is valid");
            } else {
                return new TokenValidationResponse(false, null, null, "Token is expired or invalid");
            }
        } catch (Exception e) {
            logger.error("Token validation error: {}", e.getMessage());
            return new TokenValidationResponse(false, null, null, "Invalid token: " + e.getMessage());
        }
    }

    @Override
    public User getUserByUsername(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new InvalidCredentialsException("User not found: " + username));
        user.setPassword(null);
        return user;
    }
}
