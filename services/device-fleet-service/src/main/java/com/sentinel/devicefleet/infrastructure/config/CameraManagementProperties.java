package com.sentinel.devicefleet.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/** RF01: integração com o endpoint de consulta de gateway do camera-management-service. */
@ConfigurationProperties(prefix = "sentinel.integration.camera-management")
public record CameraManagementProperties(String baseUrl, Duration connectTimeout, Duration readTimeout) {
}
