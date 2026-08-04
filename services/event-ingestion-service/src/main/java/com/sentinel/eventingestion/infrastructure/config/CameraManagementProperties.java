package com.sentinel.eventingestion.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/** RF03: integração com o endpoint de validação de câmera do camera-management-service. */
@ConfigurationProperties(prefix = "sentinel.integration.camera-management")
public record CameraManagementProperties(String baseUrl, Duration cacheTtl, Duration connectTimeout, Duration readTimeout) {
}
