package com.sentinel.alerting.application.usecase;

import com.sentinel.alerting.application.port.out.NotificationRuleRepositoryPort;
import com.sentinel.alerting.domain.model.NotificationChannel;
import com.sentinel.alerting.domain.model.NotificationRule;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ListNotificationRulesUseCaseImplTest {

    @Mock
    private NotificationRuleRepositoryPort ruleRepository;

    @Test
    void retornaRegrasCadastradasParaOSite() {
        UUID siteId = UUID.randomUUID();
        NotificationRule rule = new NotificationRule(
                UUID.randomUUID(), siteId, "object.abandoned", NotificationChannel.EMAIL, List.of("ops@example.com"));
        when(ruleRepository.findBySiteId(siteId)).thenReturn(List.of(rule));

        List<NotificationRule> result = new ListNotificationRulesUseCaseImpl(ruleRepository).listBySite(siteId);

        assertThat(result).containsExactly(rule);
    }
}
