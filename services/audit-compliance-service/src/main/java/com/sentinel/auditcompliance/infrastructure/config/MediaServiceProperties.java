package com.sentinel.auditcompliance.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * RF03/RF04: integração com o contrato de retenção em lote do media-service —
 * {@code GET /api/v1/media/retention-inventory} e {@code DELETE
 * /api/v1/media/retention?olderThan=}, definido nesta sessão (ver
 * MediaRetentionAdapter e specs/progress.md, Log de decisões: esses dois
 * endpoints ainda não existem no media-service, sessão futura naquele serviço
 * precisa implementá-los). {@code token} é um JWT de sistema (escopo ADMIN)
 * usado nas chamadas em background do job de retenção, sem requisição de
 * usuário para propagar — diferente do padrão "on behalf of" do
 * analytics-api-service (ForwardAuthorizationInterceptor), que só funciona no
 * contexto síncrono de uma requisição HTTP recebida.
 */
@ConfigurationProperties(prefix = "sentinel.integration.media-service")
public record MediaServiceProperties(String baseUrl, Duration connectTimeout, Duration readTimeout, String token) {
}
