package com.sentinel.auth.application.usecase;

import com.sentinel.auth.application.port.out.UserRepositoryPort;
import com.sentinel.auth.domain.exception.UserNotFoundException;
import com.sentinel.auth.domain.model.Role;
import com.sentinel.auth.domain.model.User;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChangeUserRoleUseCaseImplTest {

    @Mock
    private UserRepositoryPort userRepository;

    private ChangeUserRoleUseCaseImpl changeUserRoleUseCase;

    @BeforeEach
    void setUp() {
        changeUserRoleUseCase = new ChangeUserRoleUseCaseImpl(userRepository);
    }

    @Test
    void updatesRoleOfExistingUser() {
        UUID tenantId = UUID.randomUUID();
        User user = new User(UUID.randomUUID(), "a@b.com", "hash", Role.VISUALIZADOR, true, Instant.now(), tenantId);
        when(userRepository.findById(user.id())).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User updated = changeUserRoleUseCase.changeRole(tenantId, user.id(), Role.ADMIN);

        assertThat(updated.role()).isEqualTo(Role.ADMIN);
    }

    @Test
    void rejectsUnknownUser() {
        UUID unknownId = UUID.randomUUID();
        when(userRepository.findById(unknownId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> changeUserRoleUseCase.changeRole(UUID.randomUUID(), unknownId, Role.ADMIN))
                .isInstanceOf(UserNotFoundException.class);
    }

    @Test
    void rejectsUserFromDifferentTenant() {
        User user = new User(UUID.randomUUID(), "a@b.com", "hash", Role.VISUALIZADOR, true, Instant.now(),
                UUID.randomUUID());
        when(userRepository.findById(user.id())).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> changeUserRoleUseCase.changeRole(UUID.randomUUID(), user.id(), Role.ADMIN))
                .isInstanceOf(UserNotFoundException.class);
    }
}
