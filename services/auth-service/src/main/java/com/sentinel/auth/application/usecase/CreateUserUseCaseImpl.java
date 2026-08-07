package com.sentinel.auth.application.usecase;

import com.sentinel.auth.application.port.in.CreateUserUseCase;
import com.sentinel.auth.application.port.out.PasswordHasherPort;
import com.sentinel.auth.application.port.out.UserRepositoryPort;
import com.sentinel.auth.domain.exception.UserAlreadyExistsException;
import com.sentinel.auth.domain.model.Role;
import com.sentinel.auth.domain.model.User;

import java.time.Clock;
import java.util.UUID;

public class CreateUserUseCaseImpl implements CreateUserUseCase {

    private final UserRepositoryPort userRepository;
    private final PasswordHasherPort passwordHasher;
    private final Clock clock;

    public CreateUserUseCaseImpl(UserRepositoryPort userRepository, PasswordHasherPort passwordHasher, Clock clock) {
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
        this.clock = clock;
    }

    @Override
    public User createUser(String email, String rawPassword, Role role, UUID tenantId) {
        if (userRepository.existsByEmail(email)) {
            throw new UserAlreadyExistsException(email);
        }

        User user = new User(
                UUID.randomUUID(),
                email,
                passwordHasher.hash(rawPassword),
                role,
                true,
                clock.instant(),
                tenantId);

        return userRepository.save(user);
    }
}
