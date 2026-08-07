package com.sentinel.auth.domain.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserTest {

    @Test
    void inactiveUserCannotAuthenticate() {
        User user = new User(UUID.randomUUID(), "a@b.com", "hash", Role.OPERADOR, false, Instant.now(),
                UUID.randomUUID());

        assertThat(user.canAuthenticate()).isFalse();
    }

    @Test
    void activeUserCanAuthenticate() {
        User user = new User(UUID.randomUUID(), "a@b.com", "hash", Role.OPERADOR, true, Instant.now(),
                UUID.randomUUID());

        assertThat(user.canAuthenticate()).isTrue();
    }

    @Test
    void withRoleReturnsNewInstanceKeepingOtherFields() {
        User user = new User(UUID.randomUUID(), "a@b.com", "hash", Role.VISUALIZADOR, true, Instant.now(),
                UUID.randomUUID());

        User promoted = user.withRole(Role.ADMIN);

        assertThat(promoted.role()).isEqualTo(Role.ADMIN);
        assertThat(promoted.id()).isEqualTo(user.id());
        assertThat(user.role()).isEqualTo(Role.VISUALIZADOR);
    }

    @Test
    void rejectsBlankEmail() {
        assertThatThrownBy(() -> new User(
                UUID.randomUUID(), " ", "hash", Role.ADMIN, true, Instant.now(), UUID.randomUUID()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsNullTenantId() {
        assertThatThrownBy(() -> new User(UUID.randomUUID(), "a@b.com", "hash", Role.ADMIN, true, Instant.now(), null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
