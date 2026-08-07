package com.sentinel.auth.application.usecase;

import com.sentinel.auth.application.port.in.PagedResult;
import com.sentinel.auth.application.port.out.UserRepositoryPort;
import com.sentinel.auth.domain.model.Role;
import com.sentinel.auth.domain.model.User;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ListUsersUseCaseImplTest {

    @Mock
    private UserRepositoryPort userRepository;

    private ListUsersUseCaseImpl listUsersUseCase;

    @BeforeEach
    void setUp() {
        listUsersUseCase = new ListUsersUseCaseImpl(userRepository);
    }

    @Test
    void wrapsRepositoryDataIntoPagedResult() {
        UUID tenantId = UUID.randomUUID();
        User user = new User(UUID.randomUUID(), "a@b.com", "hash", Role.OPERADOR, true, Instant.now(), tenantId);
        when(userRepository.findAllByTenant(tenantId, 0, 20)).thenReturn(List.of(user));
        when(userRepository.countByTenant(tenantId)).thenReturn(1L);

        PagedResult<User> result = listUsersUseCase.listUsers(tenantId, 0, 20);

        assertThat(result.content()).containsExactly(user);
        assertThat(result.page()).isZero();
        assertThat(result.size()).isEqualTo(20);
        assertThat(result.totalElements()).isEqualTo(1);
        assertThat(result.totalPages()).isEqualTo(1);
    }
}
