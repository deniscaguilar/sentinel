package com.sentinel.cameramanagement.infrastructure.web.controller;

import com.sentinel.cameramanagement.application.port.in.CreateGatewayUseCase;
import com.sentinel.cameramanagement.application.port.in.GetGatewayUseCase;
import com.sentinel.cameramanagement.application.port.in.ListGatewaysUseCase;
import com.sentinel.cameramanagement.application.port.in.UpdateGatewayUseCase;
import com.sentinel.cameramanagement.infrastructure.config.AuthenticatedUser;
import com.sentinel.cameramanagement.infrastructure.web.dto.CreateGatewayRequest;
import com.sentinel.cameramanagement.infrastructure.web.dto.GatewayResponse;
import com.sentinel.cameramanagement.infrastructure.web.dto.PagedResponse;
import com.sentinel.cameramanagement.infrastructure.web.dto.UpdateGatewayRequest;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/gateways")
public class GatewayController {

    private static final int DEFAULT_PAGE_SIZE = 20;

    private final CreateGatewayUseCase createGatewayUseCase;
    private final GetGatewayUseCase getGatewayUseCase;
    private final ListGatewaysUseCase listGatewaysUseCase;
    private final UpdateGatewayUseCase updateGatewayUseCase;

    public GatewayController(
            CreateGatewayUseCase createGatewayUseCase,
            GetGatewayUseCase getGatewayUseCase,
            ListGatewaysUseCase listGatewaysUseCase,
            UpdateGatewayUseCase updateGatewayUseCase) {
        this.createGatewayUseCase = createGatewayUseCase;
        this.getGatewayUseCase = getGatewayUseCase;
        this.listGatewaysUseCase = listGatewaysUseCase;
        this.updateGatewayUseCase = updateGatewayUseCase;
    }

    @PostMapping
    public ResponseEntity<GatewayResponse> create(@Valid @RequestBody CreateGatewayRequest request) {
        GatewayResponse response = GatewayResponse.from(createGatewayUseCase.createGateway(
                request.siteId(), request.modelVersion(), cameraIdsOrEmpty(request.cameraIds()),
                AuthenticatedUser.current().tenantId()));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    public GatewayResponse get(@PathVariable UUID id) {
        return GatewayResponse.from(getGatewayUseCase.getGateway(id));
    }

    @GetMapping
    public PagedResponse<GatewayResponse> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "" + DEFAULT_PAGE_SIZE) int size) {
        return PagedResponse.from(listGatewaysUseCase.listGateways(page, size), GatewayResponse::from);
    }

    @PutMapping("/{id}")
    public GatewayResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateGatewayRequest request) {
        return GatewayResponse.from(
                updateGatewayUseCase.updateGateway(id, request.modelVersion(), cameraIdsOrEmpty(request.cameraIds())));
    }

    private static Set<UUID> cameraIdsOrEmpty(Set<UUID> cameraIds) {
        return cameraIds == null ? Collections.emptySet() : cameraIds;
    }
}
