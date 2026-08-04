package com.sentinel.auth.application.usecase;

import com.sentinel.auth.application.port.in.AuthTokens;
import com.sentinel.auth.application.port.in.LoginUseCase;
import com.sentinel.auth.application.port.out.PasswordHasherPort;
import com.sentinel.auth.application.port.out.UserRepositoryPort;
import com.sentinel.auth.domain.exception.InvalidCredentialsException;
import com.sentinel.auth.domain.model.User;

public class LoginUseCaseImpl implements LoginUseCase {

    private final UserRepositoryPort userRepository;
    private final PasswordHasherPort passwordHasher;
    private final AuthTokenFactory authTokenFactory;

    public LoginUseCaseImpl(
            UserRepositoryPort userRepository,
            PasswordHasherPort passwordHasher,
            AuthTokenFactory authTokenFactory) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
        this.authTokenFactory = authTokenFactory;
    }

    @Override
    public AuthTokens login(String email, String rawPassword) {
        User user = userRepository.findByEmail(email)
                .filter(User::canAuthenticate)
                .orElseThrow(InvalidCredentialsException::new);

        if (!passwordHasher.matches(rawPassword, user.passwordHash())) {
            throw new InvalidCredentialsException();
        }

        return authTokenFactory.issueFor(user);
    }
}
