package com.sentinel.auth.application.usecase;

import com.sentinel.auth.application.port.out.PasswordHasherPort;
import com.sentinel.auth.application.port.out.UserRepositoryPort;
import com.sentinel.auth.domain.exception.UserAlreadyExistsException;
import com.sentinel.auth.domain.model.Role;
import com.sentinel.auth.domain.model.User;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreateUserUseCaseImplTest {

    private static final Instant NOW = Instant.parse("2026-08-02T12:00:00Z");

    @Mock
    private UserRepositoryPort userRepository;
    @Mock
    private PasswordHasherPort passwordHasher;

    private CreateUserUseCaseImpl createUserUseCase;

    @BeforeEach
    void setUp() {
        createUserUseCase = new CreateUserUseCaseImpl(userRepository, passwordHasher, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static final UUID TENANT_ID = UUID.randomUUID();

    @Test
    void createsActiveUserWithHashedPassword() {
        when(userRepository.existsByEmail("new@sentinel.local")).thenReturn(false);
        when(passwordHasher.hash("raw-password")).thenReturn("bcrypt-hash");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User created = createUserUseCase.createUser("new@sentinel.local", "raw-password", Role.OPERADOR, TENANT_ID);

        assertThat(created.email()).isEqualTo("new@sentinel.local");
        assertThat(created.passwordHash()).isEqualTo("bcrypt-hash");
        assertThat(created.role()).isEqualTo(Role.OPERADOR);
        assertThat(created.active()).isTrue();
        assertThat(created.createdAt()).isEqualTo(NOW);
        assertThat(created.tenantId()).isEqualTo(TENANT_ID);
    }

    @Test
    void rejectsDuplicateEmail() {
        when(userRepository.existsByEmail("existing@sentinel.local")).thenReturn(true);

        assertThatThrownBy(() -> createUserUseCase.createUser(
                "existing@sentinel.local", "raw-password", Role.ADMIN, TENANT_ID))
                .isInstanceOf(UserAlreadyExistsException.class);
    }

    @Test
    void neverPersistsRawPassword() {
        when(userRepository.existsByEmail(any())).thenReturn(false);
        when(passwordHasher.hash(any())).thenReturn("bcrypt-hash");
        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        when(userRepository.save(captor.capture())).thenAnswer(invocation -> invocation.getArgument(0));

        createUserUseCase.createUser("new@sentinel.local", "super-secret", Role.VISUALIZADOR, TENANT_ID);

        assertThat(captor.getValue().passwordHash()).isNotEqualTo("super-secret");
    }
}
