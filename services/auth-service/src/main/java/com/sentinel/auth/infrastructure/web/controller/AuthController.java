package com.sentinel.auth.infrastructure.web.controller;

import com.sentinel.auth.application.port.in.LoginUseCase;
import com.sentinel.auth.application.port.in.LogoutUseCase;
import com.sentinel.auth.application.port.in.RefreshTokenUseCase;
import com.sentinel.auth.infrastructure.config.RsaKeyProvider;
import com.sentinel.auth.infrastructure.web.dto.AuthTokensResponse;
import com.sentinel.auth.infrastructure.web.dto.LoginRequest;
import com.sentinel.auth.infrastructure.web.dto.LogoutRequest;
import com.sentinel.auth.infrastructure.web.dto.PublicKeyResponse;
import com.sentinel.auth.infrastructure.web.dto.RefreshRequest;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final LoginUseCase loginUseCase;
    private final RefreshTokenUseCase refreshTokenUseCase;
    private final LogoutUseCase logoutUseCase;
    private final RsaKeyProvider rsaKeyProvider;

    public AuthController(
            LoginUseCase loginUseCase,
            RefreshTokenUseCase refreshTokenUseCase,
            LogoutUseCase logoutUseCase,
            RsaKeyProvider rsaKeyProvider) {
        this.loginUseCase = loginUseCase;
        this.refreshTokenUseCase = refreshTokenUseCase;
        this.logoutUseCase = logoutUseCase;
        this.rsaKeyProvider = rsaKeyProvider;
    }

    @PostMapping("/login")
    public AuthTokensResponse login(@Valid @RequestBody LoginRequest request) {
        return AuthTokensResponse.from(loginUseCase.login(request.email(), request.password()));
    }

    @PostMapping("/refresh")
    public AuthTokensResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return AuthTokensResponse.from(refreshTokenUseCase.refresh(request.refreshToken()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody LogoutRequest request) {
        logoutUseCase.logout(request.refreshToken());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/public-key")
    public PublicKeyResponse publicKey() {
        return new PublicKeyResponse("RS256", rsaKeyProvider.publicKeyPem());
    }
}
