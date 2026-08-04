package com.sentinel.media.infrastructure.config;

import com.sentinel.media.application.port.in.ApplyRetentionPolicyUseCase;
import com.sentinel.media.application.port.in.ConfirmUploadUseCase;
import com.sentinel.media.application.port.in.DeleteMediaUseCase;
import com.sentinel.media.application.port.in.GetViewUrlUseCase;
import com.sentinel.media.application.port.in.RequestUploadUrlUseCase;
import com.sentinel.media.application.port.out.MediaFileRepositoryPort;
import com.sentinel.media.application.port.out.MediaStoragePort;
import com.sentinel.media.application.usecase.ApplyRetentionPolicyUseCaseImpl;
import com.sentinel.media.application.usecase.ConfirmUploadUseCaseImpl;
import com.sentinel.media.application.usecase.DeleteMediaUseCaseImpl;
import com.sentinel.media.application.usecase.GetViewUrlUseCaseImpl;
import com.sentinel.media.application.usecase.RequestUploadUrlUseCaseImpl;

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
    public RequestUploadUrlUseCase requestUploadUrlUseCase(
            MediaStoragePort storagePort, MediaStorageProperties storageProperties) {
        return new RequestUploadUrlUseCaseImpl(storagePort, storageProperties.uploadUrlTtl());
    }

    @Bean
    public ConfirmUploadUseCase confirmUploadUseCase(
            MediaFileRepositoryPort repository, RetentionProperties retentionProperties, Clock clock) {
        return new ConfirmUploadUseCaseImpl(repository, retentionProperties.deleteAfter(), clock);
    }

    @Bean
    public GetViewUrlUseCase getViewUrlUseCase(
            MediaFileRepositoryPort repository, MediaStoragePort storagePort, MediaStorageProperties storageProperties) {
        return new GetViewUrlUseCaseImpl(repository, storagePort, storageProperties.viewUrlTtl());
    }

    @Bean
    public DeleteMediaUseCase deleteMediaUseCase(MediaFileRepositoryPort repository, MediaStoragePort storagePort) {
        return new DeleteMediaUseCaseImpl(repository, storagePort);
    }

    @Bean
    public ApplyRetentionPolicyUseCase applyRetentionPolicyUseCase(
            MediaFileRepositoryPort repository,
            MediaStoragePort storagePort,
            RetentionProperties retentionProperties,
            Clock clock) {
        return new ApplyRetentionPolicyUseCaseImpl(repository, storagePort, retentionProperties.transitionAfter(), clock);
    }
}
