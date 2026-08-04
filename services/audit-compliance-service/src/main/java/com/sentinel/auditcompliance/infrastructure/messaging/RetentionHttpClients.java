package com.sentinel.auditcompliance.infrastructure.messaging;

import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

/** Builder comum do cliente HTTP usado pelos adapters de {@code RetentionTargetPort}. */
final class RetentionHttpClients {

    private RetentionHttpClients() {
    }

    static RestClient build(String baseUrl, Duration connectTimeout, Duration readTimeout, String token) {
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(connectTimeout).build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(readTimeout);
        RestClient.Builder builder = RestClient.builder().baseUrl(baseUrl).requestFactory(requestFactory);
        if (token != null && !token.isBlank()) {
            builder.defaultHeader("Authorization", "Bearer " + token);
        }
        return builder.build();
    }
}
