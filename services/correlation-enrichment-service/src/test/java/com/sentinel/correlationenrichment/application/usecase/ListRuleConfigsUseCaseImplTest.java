package com.sentinel.correlationenrichment.application.usecase;

import com.sentinel.correlationenrichment.application.port.out.RuleConfigRepositoryPort;
import com.sentinel.correlationenrichment.domain.model.EventType;
import com.sentinel.correlationenrichment.domain.model.RuleConfig;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ListRuleConfigsUseCaseImplTest {

    @Mock
    private RuleConfigRepositoryPort ruleConfigRepository;

    @Test
    void retornaUmaEntradaParaCadaEventTypeConhecido() {
        when(ruleConfigRepository.findByEventType(any())).thenReturn(Optional.empty());

        var result = new ListRuleConfigsUseCaseImpl(ruleConfigRepository).listAll();

        assertThat(result).hasSize(EventType.values().length);
        assertThat(result).extracting(RuleConfig::eventType).containsExactlyInAnyOrder(EventType.values());
    }

    @Test
    void usaDefaultsQuandoNaoHaLinhaNoBancoParaOEventType() {
        RuleConfig stored = new RuleConfig(EventType.PERSON_COUNT, Duration.ofSeconds(99), 5, "campo", 1.0);
        when(ruleConfigRepository.findByEventType(any())).thenReturn(Optional.empty());
        when(ruleConfigRepository.findByEventType(EventType.PERSON_COUNT)).thenReturn(Optional.of(stored));

        var result = new ListRuleConfigsUseCaseImpl(ruleConfigRepository).listAll();

        RuleConfig queueDetected = result.stream()
                .filter(rc -> rc.eventType() == EventType.QUEUE_DETECTED)
                .findFirst()
                .orElseThrow();
        assertThat(queueDetected).isEqualTo(RuleConfig.defaults(EventType.QUEUE_DETECTED));

        RuleConfig personCount = result.stream()
                .filter(rc -> rc.eventType() == EventType.PERSON_COUNT)
                .findFirst()
                .orElseThrow();
        assertThat(personCount).isEqualTo(stored);
    }
}
