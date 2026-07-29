package com.upi.api.controller;

import com.upi.api.dto.AuthResponse;
import com.upi.api.dto.LoginRequest;
import com.upi.api.dto.RefreshRequest;
import com.upi.api.dto.RegisterRequest;
import com.upi.application.auth.LoginService;
import com.upi.application.auth.RegisterUserService;
import com.upi.domain.exception.DomainException;
import com.upi.domain.ports.out.UserRepositoryPort;
import com.upi.domain.user.User;
import com.upi.infra.security.JwtTokenProvider;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Auth", description = "Registration, login, token refresh")
public class AuthController {

    private final RegisterUserService registerUserService;
    private final LoginService loginService;
    private final JwtTokenProvider tokenProvider;
    private final UserRepositoryPort userRepository;

    public AuthController(RegisterUserService registerUserService,
                          LoginService loginService,
                          JwtTokenProvider tokenProvider,
                          UserRepositoryPort userRepository) {
        this.registerUserService = registerUserService;
        this.loginService = loginService;
        this.tokenProvider = tokenProvider;
        this.userRepository = userRepository;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        User user = registerUserService.register(request.email(), request.password());
        LoginService.AuthResult result = loginService.login(request.email(), request.password());
        return ResponseEntity.ok(new AuthResponse(
                result.accessToken(), result.refreshToken(), user.getId().toString()));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        LoginService.AuthResult result = loginService.login(request.email(), request.password());
        return ResponseEntity.ok(new AuthResponse(
                result.accessToken(), result.refreshToken(), result.userId().toString()));
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        var userId = tokenProvider.validateAndExtractUserId(request.refreshToken());
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UserNoLongerExistsException(userId.toString()));
        String newAccessToken = tokenProvider.generateAccessToken(userId, user.getEmail());
        return ResponseEntity.ok(new AuthResponse(newAccessToken, request.refreshToken(), userId.toString()));
    }

    public static class UserNoLongerExistsException extends DomainException {
        public UserNoLongerExistsException(String userId) {
            super("User no longer exists: " + userId);
        }
    }
}
