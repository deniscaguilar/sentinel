package com.sentinel.alerting.infrastructure.web.controller;

import com.sentinel.alerting.application.port.in.CreateNotificationRuleUseCase;
import com.sentinel.alerting.application.port.in.NotificationRuleCommand;
import com.sentinel.alerting.domain.model.NotificationChannel;
import com.sentinel.alerting.domain.model.NotificationRule;
import com.sentinel.alerting.infrastructure.web.dto.NotificationRuleRequest;
import com.sentinel.alerting.infrastructure.web.dto.NotificationRuleResponse;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** RF02: cadastro de destinatário(s) por site/tipo de incidente, sem hardcode. */
@RestController
@RequestMapping("/api/v1/notification-rules")
public class NotificationRuleController {

    private final CreateNotificationRuleUseCase createNotificationRuleUseCase;

    public NotificationRuleController(CreateNotificationRuleUseCase createNotificationRuleUseCase) {
        this.createNotificationRuleUseCase = createNotificationRuleUseCase;
    }

    @PostMapping
    public NotificationRuleResponse create(@Valid @RequestBody NotificationRuleRequest request) {
        NotificationChannel channel = NotificationChannel.fromWireValue(request.channel())
                .orElseThrow(() -> new IllegalArgumentException("channel desconhecido: " + request.channel()));

        NotificationRuleCommand command =
                new NotificationRuleCommand(request.siteId(), request.incidentType(), channel, request.recipients());

        NotificationRule created = createNotificationRuleUseCase.create(command);
        return NotificationRuleResponse.from(created);
    }
}
