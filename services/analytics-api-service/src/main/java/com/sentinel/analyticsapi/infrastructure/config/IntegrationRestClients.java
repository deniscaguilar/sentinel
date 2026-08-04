package com.sentinel.analyticsapi.infrastructure.config;

import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;

/** Fábrica compartilhada dos três RestClient de saída (mesmo padrão do CameraValidationClient do event-ingestion-service). */
final class IntegrationRestClients {

    private IntegrationRestClients() {
    }

    static RestClient build(IntegrationProperties.Endpoint endpoint, ClientHttpRequestInterceptor authInterceptor) {
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(endpoint.connectTimeout()).build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(endpoint.readTimeout());
        return RestClient.builder()
                .baseUrl(endpoint.baseUrl())
                .requestFactory(requestFactory)
                .requestInterceptor(authInterceptor)
                .build();
    }
}
