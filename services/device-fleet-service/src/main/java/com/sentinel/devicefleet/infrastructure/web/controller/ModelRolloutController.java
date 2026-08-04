package com.sentinel.devicefleet.infrastructure.web.controller;

import com.sentinel.devicefleet.application.port.in.CreateModelRolloutUseCase;
import com.sentinel.devicefleet.application.port.in.GetModelRolloutUseCase;
import com.sentinel.devicefleet.domain.model.ModelRollout;
import com.sentinel.devicefleet.infrastructure.web.dto.CreateModelRolloutRequest;
import com.sentinel.devicefleet.infrastructure.web.dto.ModelRolloutResponse;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** RF04: disparo e consulta de atualização de versão do modelo YOLOX. */
@RestController
@RequestMapping("/api/v1/fleet/rollouts")
public class ModelRolloutController {

    private final CreateModelRolloutUseCase createModelRolloutUseCase;
    private final GetModelRolloutUseCase getModelRolloutUseCase;

    public ModelRolloutController(
            CreateModelRolloutUseCase createModelRolloutUseCase, GetModelRolloutUseCase getModelRolloutUseCase) {
        this.createModelRolloutUseCase = createModelRolloutUseCase;
        this.getModelRolloutUseCase = getModelRolloutUseCase;
    }

    @PostMapping
    public ResponseEntity<ModelRolloutResponse> create(@Valid @RequestBody CreateModelRolloutRequest request) {
        ModelRollout rollout = createModelRolloutUseCase.createRollout(request.targetModelVersion(), request.gatewayIds());
        return ResponseEntity.status(HttpStatus.CREATED).body(ModelRolloutResponse.from(rollout));
    }

    @GetMapping("/{id}")
    public ModelRolloutResponse get(@PathVariable UUID id) {
        return ModelRolloutResponse.from(getModelRolloutUseCase.getRollout(id));
    }
}
