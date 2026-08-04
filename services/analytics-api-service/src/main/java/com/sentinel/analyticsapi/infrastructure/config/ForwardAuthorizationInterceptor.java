package com.sentinel.analyticsapi.infrastructure.config;

import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.io.IOException;
import java.util.Optional;

/**
 * Este serviço não tem identidade própria de sistema — cada chamada aos
 * demais serviços (correlation-enrichment-service, alerting-service,
 * media-service) é feita "on behalf of" do usuário autenticado que chamou
 * este endpoint, propagando o mesmo Authorization recebido. Isso funciona
 * porque os READ_ROLES deste serviço são exatamente os mesmos exigidos pelos
 * endpoints de leitura daqueles serviços (ADMIN/OPERADOR/VISUALIZADOR) — ver
 * Log de decisões em specs/progress.md. Só funciona na thread original da
 * requisição HTTP (sem troca manual de thread entre a leitura do header e a
 * chamada HTTP de saída).
 */
@Component
class ForwardAuthorizationInterceptor implements ClientHttpRequestInterceptor {

    private static final String AUTHORIZATION_HEADER = "Authorization";

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
            throws IOException {
        currentAuthorizationHeader().ifPresent(value -> request.getHeaders().set(AUTHORIZATION_HEADER, value));
        return execution.execute(request, body);
    }

    private static Optional<String> currentAuthorizationHeader() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (!(attributes instanceof ServletRequestAttributes servletAttributes)) {
            return Optional.empty();
        }
        return Optional.ofNullable(servletAttributes.getRequest().getHeader(AUTHORIZATION_HEADER));
    }
}
