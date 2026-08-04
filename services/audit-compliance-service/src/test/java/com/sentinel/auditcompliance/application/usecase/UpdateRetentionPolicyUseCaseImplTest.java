package com.sentinel.auditcompliance.application.usecase;

import com.sentinel.auditcompliance.application.port.out.RetentionPolicyRepositoryPort;
import com.sentinel.auditcompliance.domain.exception.InvalidRetentionPolicyException;
import com.sentinel.auditcompliance.domain.model.RetentionPolicy;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Cobre RF03 sem contexto Spring — mocka os ports, como definido em architecture-patterns.md. */
class UpdateRetentionPolicyUseCaseImplTest {

    @Test
    void atualizaPoliticaValida() {
        RetentionPolicyRepositoryPort repository = mock(RetentionPolicyRepositoryPort.class);
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        var useCase = new UpdateRetentionPolicyUseCaseImpl(repository);

        RetentionPolicy result = useCase.updatePolicy("media", 30);

        assertThat(result).isEqualTo(new RetentionPolicy("media", 30));
    }

    @Test
    void rejeitaRetentionDaysNaoPositivoSemChamarORepositorio() {
        RetentionPolicyRepositoryPort repository = mock(RetentionPolicyRepositoryPort.class);
        var useCase = new UpdateRetentionPolicyUseCaseImpl(repository);

        assertThatThrownBy(() -> useCase.updatePolicy("media", 0))
                .isInstanceOf(InvalidRetentionPolicyException.class);

        verify(repository, never()).save(any());
    }
}
