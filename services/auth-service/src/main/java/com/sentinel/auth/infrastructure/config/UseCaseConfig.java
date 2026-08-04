package com.sentinel.auth.infrastructure.config;

import com.sentinel.auth.application.port.in.ChangeUserRoleUseCase;
import com.sentinel.auth.application.port.in.CreateUserUseCase;
import com.sentinel.auth.application.port.in.ListUsersUseCase;
import com.sentinel.auth.application.port.in.LoginUseCase;
import com.sentinel.auth.application.port.in.LogoutUseCase;
import com.sentinel.auth.application.port.in.RefreshTokenUseCase;
import com.sentinel.auth.application.port.out.PasswordHasherPort;
import com.sentinel.auth.application.port.out.RefreshTokenRepositoryPort;
import com.sentinel.auth.application.port.out.TokenIssuerPort;
import com.sentinel.auth.application.port.out.UserRepositoryPort;
import com.sentinel.auth.application.usecase.AuthTokenFactory;
import com.sentinel.auth.application.usecase.ChangeUserRoleUseCaseImpl;
import com.sentinel.auth.application.usecase.CreateUserUseCaseImpl;
import com.sentinel.auth.application.usecase.ListUsersUseCaseImpl;
import com.sentinel.auth.application.usecase.LoginUseCaseImpl;
import com.sentinel.auth.application.usecase.LogoutUseCaseImpl;
import com.sentinel.auth.application.usecase.RefreshTokenUseCaseImpl;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Único ponto do sistema que constrói os usecases (POJOs puros, sem anotações
 * Spring) e os conecta aos adapters de infraestrutura — mantém
 * application/usecase testável sem contexto Spring.
 */
@Configuration
public class UseCaseConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public AuthTokenFactory authTokenFactory(
            TokenIssuerPort tokenIssuer,
            RefreshTokenRepositoryPort refreshTokenRepository,
            JwtProperties jwtProperties,
            Clock clock) {
        return new AuthTokenFactory(tokenIssuer, refreshTokenRepository, jwtProperties.refreshTokenTtl(), clock);
    }

    @Bean
    public LoginUseCase loginUseCase(
            UserRepositoryPort userRepository,
            PasswordHasherPort passwordHasher,
            AuthTokenFactory authTokenFactory) {
        return new LoginUseCaseImpl(userRepository, passwordHasher, authTokenFactory);
    }

    @Bean
    public RefreshTokenUseCase refreshTokenUseCase(
            RefreshTokenRepositoryPort refreshTokenRepository,
            UserRepositoryPort userRepository,
            AuthTokenFactory authTokenFactory,
            Clock clock) {
        return new RefreshTokenUseCaseImpl(refreshTokenRepository, userRepository, authTokenFactory, clock);
    }

    @Bean
    public LogoutUseCase logoutUseCase(RefreshTokenRepositoryPort refreshTokenRepository) {
        return new LogoutUseCaseImpl(refreshTokenRepository);
    }

    @Bean
    public CreateUserUseCase createUserUseCase(
            UserRepositoryPort userRepository, PasswordHasherPort passwordHasher, Clock clock) {
        return new CreateUserUseCaseImpl(userRepository, passwordHasher, clock);
    }

    @Bean
    public ListUsersUseCase listUsersUseCase(UserRepositoryPort userRepository) {
        return new ListUsersUseCaseImpl(userRepository);
    }

    @Bean
    public ChangeUserRoleUseCase changeUserRoleUseCase(UserRepositoryPort userRepository) {
        return new ChangeUserRoleUseCaseImpl(userRepository);
    }
}
