package com.webshop.order.client;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

@Component
@RequiredArgsConstructor
public class UserClient {

    private final WebClient.Builder webClientBuilder;

    @Value("${auth.service.url:http://auth-service:8083}")
    private String authServiceUrl;

    public void validateUser(Long id) {
        webClientBuilder.build()
                .get()
                .uri(authServiceUrl + "/auth/users/" + id)
                .retrieve()
                .toBodilessEntity()
                .block();
    }
}
