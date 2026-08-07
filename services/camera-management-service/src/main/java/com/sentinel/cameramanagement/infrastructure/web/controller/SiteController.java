package com.sentinel.cameramanagement.infrastructure.web.controller;

import com.sentinel.cameramanagement.application.port.in.CreateSiteUseCase;
import com.sentinel.cameramanagement.application.port.in.GetSiteUseCase;
import com.sentinel.cameramanagement.application.port.in.ListCamerasBySiteUseCase;
import com.sentinel.cameramanagement.application.port.in.ListSitesUseCase;
import com.sentinel.cameramanagement.application.port.in.UpdateSiteUseCase;
import com.sentinel.cameramanagement.infrastructure.config.AuthenticatedUser;
import com.sentinel.cameramanagement.infrastructure.web.dto.CameraResponse;
import com.sentinel.cameramanagement.infrastructure.web.dto.CreateSiteRequest;
import com.sentinel.cameramanagement.infrastructure.web.dto.PagedResponse;
import com.sentinel.cameramanagement.infrastructure.web.dto.SiteResponse;
import com.sentinel.cameramanagement.infrastructure.web.dto.UpdateSiteRequest;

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

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/sites")
public class SiteController {

    private static final int DEFAULT_PAGE_SIZE = 20;

    private final CreateSiteUseCase createSiteUseCase;
    private final ListSitesUseCase listSitesUseCase;
    private final GetSiteUseCase getSiteUseCase;
    private final UpdateSiteUseCase updateSiteUseCase;
    private final ListCamerasBySiteUseCase listCamerasBySiteUseCase;

    public SiteController(
            CreateSiteUseCase createSiteUseCase,
            ListSitesUseCase listSitesUseCase,
            GetSiteUseCase getSiteUseCase,
            UpdateSiteUseCase updateSiteUseCase,
            ListCamerasBySiteUseCase listCamerasBySiteUseCase) {
        this.createSiteUseCase = createSiteUseCase;
        this.listSitesUseCase = listSitesUseCase;
        this.getSiteUseCase = getSiteUseCase;
        this.updateSiteUseCase = updateSiteUseCase;
        this.listCamerasBySiteUseCase = listCamerasBySiteUseCase;
    }

    @PostMapping
    public ResponseEntity<SiteResponse> create(@Valid @RequestBody CreateSiteRequest request) {
        SiteResponse response = SiteResponse.from(createSiteUseCase.createSite(
                request.name(), request.address(), AuthenticatedUser.current().tenantId()));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public PagedResponse<SiteResponse> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "" + DEFAULT_PAGE_SIZE) int size) {
        return PagedResponse.from(listSitesUseCase.listSites(page, size), SiteResponse::from);
    }

    @GetMapping("/{id}")
    public SiteResponse get(@PathVariable UUID id) {
        return SiteResponse.from(getSiteUseCase.getSite(id));
    }

    @PutMapping("/{id}")
    public SiteResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateSiteRequest request) {
        return SiteResponse.from(
                updateSiteUseCase.updateSite(id, request.name(), request.address(), request.status()));
    }

    @GetMapping("/{id}/cameras")
    public PagedResponse<CameraResponse> listCameras(
            @PathVariable UUID id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "" + DEFAULT_PAGE_SIZE) int size) {
        return PagedResponse.from(listCamerasBySiteUseCase.listCamerasBySite(id, page, size), CameraResponse::from);
    }
}
