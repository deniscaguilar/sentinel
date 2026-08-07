package com.sentinel.cameramanagement.infrastructure.web.controller;

import com.sentinel.cameramanagement.application.port.in.CreateCameraUseCase;
import com.sentinel.cameramanagement.application.port.in.GetCameraUseCase;
import com.sentinel.cameramanagement.application.port.in.ListCameraStatusHistoryUseCase;
import com.sentinel.cameramanagement.application.port.in.UpdateCameraStatusUseCase;
import com.sentinel.cameramanagement.application.port.in.UpdateCameraUseCase;
import com.sentinel.cameramanagement.application.port.in.ValidateCameraUseCase;
import com.sentinel.cameramanagement.infrastructure.config.AuthenticatedUser;
import com.sentinel.cameramanagement.infrastructure.web.dto.CameraResponse;
import com.sentinel.cameramanagement.infrastructure.web.dto.CameraStatusChangeResponse;
import com.sentinel.cameramanagement.infrastructure.web.dto.CameraValidationResponse;
import com.sentinel.cameramanagement.infrastructure.web.dto.CreateCameraRequest;
import com.sentinel.cameramanagement.infrastructure.web.dto.PagedResponse;
import com.sentinel.cameramanagement.infrastructure.web.dto.UpdateCameraRequest;
import com.sentinel.cameramanagement.infrastructure.web.dto.UpdateCameraStatusRequest;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/cameras")
public class CameraController {

    private static final int DEFAULT_PAGE_SIZE = 20;

    private final CreateCameraUseCase createCameraUseCase;
    private final GetCameraUseCase getCameraUseCase;
    private final UpdateCameraUseCase updateCameraUseCase;
    private final UpdateCameraStatusUseCase updateCameraStatusUseCase;
    private final ValidateCameraUseCase validateCameraUseCase;
    private final ListCameraStatusHistoryUseCase listCameraStatusHistoryUseCase;

    public CameraController(
            CreateCameraUseCase createCameraUseCase,
            GetCameraUseCase getCameraUseCase,
            UpdateCameraUseCase updateCameraUseCase,
            UpdateCameraStatusUseCase updateCameraStatusUseCase,
            ValidateCameraUseCase validateCameraUseCase,
            ListCameraStatusHistoryUseCase listCameraStatusHistoryUseCase) {
        this.createCameraUseCase = createCameraUseCase;
        this.getCameraUseCase = getCameraUseCase;
        this.updateCameraUseCase = updateCameraUseCase;
        this.updateCameraStatusUseCase = updateCameraStatusUseCase;
        this.validateCameraUseCase = validateCameraUseCase;
        this.listCameraStatusHistoryUseCase = listCameraStatusHistoryUseCase;
    }

    @PostMapping
    public ResponseEntity<CameraResponse> create(@Valid @RequestBody CreateCameraRequest request) {
        CameraResponse response = CameraResponse.from(createCameraUseCase.createCamera(
                request.siteId(), request.model(), request.rtspUrl(), request.zones(),
                AuthenticatedUser.current().tenantId()));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{id}")
    public CameraResponse get(@PathVariable UUID id) {
        return CameraResponse.from(getCameraUseCase.getCamera(id));
    }

    @PutMapping("/{id}")
    public CameraResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateCameraRequest request) {
        return CameraResponse.from(
                updateCameraUseCase.updateCamera(id, request.model(), request.rtspUrl(), request.zones()));
    }

    @PatchMapping("/{id}/status")
    public CameraResponse updateStatus(@PathVariable UUID id, @Valid @RequestBody UpdateCameraStatusRequest request) {
        return CameraResponse.from(updateCameraStatusUseCase.updateStatus(id, request.status()));
    }

    /** RF04 — consumido pelo event-ingestion-service; RNF01 exige resposta em &lt; 100ms. */
    @GetMapping("/{id}/validate")
    public CameraValidationResponse validate(@PathVariable UUID id) {
        return CameraValidationResponse.from(validateCameraUseCase.validate(id));
    }

    @GetMapping("/{id}/status-history")
    public PagedResponse<CameraStatusChangeResponse> statusHistory(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "" + DEFAULT_PAGE_SIZE) int size) {
        return PagedResponse.from(
                listCameraStatusHistoryUseCase.listHistory(id, page, size), CameraStatusChangeResponse::from);
    }
}
