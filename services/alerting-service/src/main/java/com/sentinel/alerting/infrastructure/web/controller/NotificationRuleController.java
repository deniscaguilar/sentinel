package com.sentinel.alerting.infrastructure.web.controller;

import com.sentinel.alerting.application.port.in.CreateNotificationRuleUseCase;
import com.sentinel.alerting.application.port.in.ListNotificationRulesUseCase;
import com.sentinel.alerting.application.port.in.NotificationRuleCommand;
import com.sentinel.alerting.domain.model.NotificationChannel;
import com.sentinel.alerting.domain.model.NotificationRule;
import com.sentinel.alerting.infrastructure.web.dto.NotificationRuleRequest;
import com.sentinel.alerting.infrastructure.web.dto.NotificationRuleResponse;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** RF02: cadastro e consulta de destinatário(s) por site/tipo de incidente, sem hardcode. */
@RestController
@RequestMapping("/api/v1/notification-rules")
public class NotificationRuleController {

    private final CreateNotificationRuleUseCase createNotificationRuleUseCase;
    private final ListNotificationRulesUseCase listNotificationRulesUseCase;

    public NotificationRuleController(
            CreateNotificationRuleUseCase createNotificationRuleUseCase,
            ListNotificationRulesUseCase listNotificationRulesUseCase) {
        this.createNotificationRuleUseCase = createNotificationRuleUseCase;
        this.listNotificationRulesUseCase = listNotificationRulesUseCase;
    }

    @GetMapping
    public List<NotificationRuleResponse> list(@RequestParam(name = "site_id") UUID siteId) {
        return listNotificationRulesUseCase.listBySite(siteId).stream().map(NotificationRuleResponse::from).toList();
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
