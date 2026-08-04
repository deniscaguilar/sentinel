package com.sentinel.cameramanagement.infrastructure.config;

import com.sentinel.cameramanagement.application.port.in.CreateCameraUseCase;
import com.sentinel.cameramanagement.application.port.in.CreateGatewayUseCase;
import com.sentinel.cameramanagement.application.port.in.CreateSiteUseCase;
import com.sentinel.cameramanagement.application.port.in.GetCameraUseCase;
import com.sentinel.cameramanagement.application.port.in.GetGatewayUseCase;
import com.sentinel.cameramanagement.application.port.in.GetSiteUseCase;
import com.sentinel.cameramanagement.application.port.in.ListCameraStatusHistoryUseCase;
import com.sentinel.cameramanagement.application.port.in.ListCamerasBySiteUseCase;
import com.sentinel.cameramanagement.application.port.in.ListGatewaysUseCase;
import com.sentinel.cameramanagement.application.port.in.ListSitesUseCase;
import com.sentinel.cameramanagement.application.port.in.UpdateCameraStatusUseCase;
import com.sentinel.cameramanagement.application.port.in.UpdateCameraUseCase;
import com.sentinel.cameramanagement.application.port.in.UpdateGatewayUseCase;
import com.sentinel.cameramanagement.application.port.in.UpdateSiteUseCase;
import com.sentinel.cameramanagement.application.port.in.ValidateCameraUseCase;
import com.sentinel.cameramanagement.application.port.out.CameraRepositoryPort;
import com.sentinel.cameramanagement.application.port.out.CameraStatusHistoryRepositoryPort;
import com.sentinel.cameramanagement.application.port.out.GatewayRepositoryPort;
import com.sentinel.cameramanagement.application.port.out.SiteRepositoryPort;
import com.sentinel.cameramanagement.application.usecase.CreateCameraUseCaseImpl;
import com.sentinel.cameramanagement.application.usecase.CreateGatewayUseCaseImpl;
import com.sentinel.cameramanagement.application.usecase.CreateSiteUseCaseImpl;
import com.sentinel.cameramanagement.application.usecase.GetCameraUseCaseImpl;
import com.sentinel.cameramanagement.application.usecase.GetGatewayUseCaseImpl;
import com.sentinel.cameramanagement.application.usecase.GetSiteUseCaseImpl;
import com.sentinel.cameramanagement.application.usecase.ListCameraStatusHistoryUseCaseImpl;
import com.sentinel.cameramanagement.application.usecase.ListCamerasBySiteUseCaseImpl;
import com.sentinel.cameramanagement.application.usecase.ListGatewaysUseCaseImpl;
import com.sentinel.cameramanagement.application.usecase.ListSitesUseCaseImpl;
import com.sentinel.cameramanagement.application.usecase.UpdateCameraStatusUseCaseImpl;
import com.sentinel.cameramanagement.application.usecase.UpdateCameraUseCaseImpl;
import com.sentinel.cameramanagement.application.usecase.UpdateGatewayUseCaseImpl;
import com.sentinel.cameramanagement.application.usecase.UpdateSiteUseCaseImpl;
import com.sentinel.cameramanagement.application.usecase.ValidateCameraUseCaseImpl;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Único ponto do sistema que constrói os usecases (POJOs puros, sem anotações
 * Spring) e os conecta aos adapters de infraestrutura — mantém
 * application/usecase testável sem contexto Spring.
 */
@Configuration
public class UseCaseConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public CreateSiteUseCase createSiteUseCase(SiteRepositoryPort siteRepository, Clock clock) {
        return new CreateSiteUseCaseImpl(siteRepository, clock);
    }

    @Bean
    public ListSitesUseCase listSitesUseCase(SiteRepositoryPort siteRepository) {
        return new ListSitesUseCaseImpl(siteRepository);
    }

    @Bean
    public GetSiteUseCase getSiteUseCase(SiteRepositoryPort siteRepository) {
        return new GetSiteUseCaseImpl(siteRepository);
    }

    @Bean
    public UpdateSiteUseCase updateSiteUseCase(SiteRepositoryPort siteRepository) {
        return new UpdateSiteUseCaseImpl(siteRepository);
    }

    @Bean
    public ListCamerasBySiteUseCase listCamerasBySiteUseCase(
            SiteRepositoryPort siteRepository, CameraRepositoryPort cameraRepository) {
        return new ListCamerasBySiteUseCaseImpl(siteRepository, cameraRepository);
    }

    @Bean
    public CreateCameraUseCase createCameraUseCase(
            SiteRepositoryPort siteRepository, CameraRepositoryPort cameraRepository, Clock clock) {
        return new CreateCameraUseCaseImpl(siteRepository, cameraRepository, clock);
    }

    @Bean
    public GetCameraUseCase getCameraUseCase(CameraRepositoryPort cameraRepository) {
        return new GetCameraUseCaseImpl(cameraRepository);
    }

    @Bean
    public UpdateCameraUseCase updateCameraUseCase(CameraRepositoryPort cameraRepository) {
        return new UpdateCameraUseCaseImpl(cameraRepository);
    }

    @Bean
    public UpdateCameraStatusUseCase updateCameraStatusUseCase(
            CameraRepositoryPort cameraRepository,
            CameraStatusHistoryRepositoryPort historyRepository,
            Clock clock) {
        return new UpdateCameraStatusUseCaseImpl(cameraRepository, historyRepository, clock);
    }

    @Bean
    public ValidateCameraUseCase validateCameraUseCase(CameraRepositoryPort cameraRepository) {
        return new ValidateCameraUseCaseImpl(cameraRepository);
    }

    @Bean
    public ListCameraStatusHistoryUseCase listCameraStatusHistoryUseCase(
            CameraRepositoryPort cameraRepository, CameraStatusHistoryRepositoryPort historyRepository) {
        return new ListCameraStatusHistoryUseCaseImpl(cameraRepository, historyRepository);
    }

    @Bean
    public CreateGatewayUseCase createGatewayUseCase(
            SiteRepositoryPort siteRepository,
            CameraRepositoryPort cameraRepository,
            GatewayRepositoryPort gatewayRepository,
            Clock clock) {
        return new CreateGatewayUseCaseImpl(siteRepository, cameraRepository, gatewayRepository, clock);
    }

    @Bean
    public GetGatewayUseCase getGatewayUseCase(GatewayRepositoryPort gatewayRepository) {
        return new GetGatewayUseCaseImpl(gatewayRepository);
    }

    @Bean
    public ListGatewaysUseCase listGatewaysUseCase(GatewayRepositoryPort gatewayRepository) {
        return new ListGatewaysUseCaseImpl(gatewayRepository);
    }

    @Bean
    public UpdateGatewayUseCase updateGatewayUseCase(
            GatewayRepositoryPort gatewayRepository, CameraRepositoryPort cameraRepository, Clock clock) {
        return new UpdateGatewayUseCaseImpl(gatewayRepository, cameraRepository, clock);
    }
}
