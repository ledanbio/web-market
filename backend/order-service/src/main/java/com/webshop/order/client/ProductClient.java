package com.webshop.order.client;

import com.webshop.order.dto.ProductDto;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class ProductClient {

    private final WebClient.Builder webClientBuilder;

    @Value("${product.service.url:http://product-service:8082}")
    private String productServiceUrl;

    public ProductDto getProduct(Long id) {
        return webClientBuilder.build()
                .get()
                .uri(productServiceUrl + "/products/" + id)
                .retrieve()
                .bodyToMono(ProductDto.class)
                .block();
    }

    public void reduceStock(Long productId, int quantity) {
        webClientBuilder.build()
                .patch()
                .uri(productServiceUrl + "/products/" + productId + "/stock")
                .bodyValue(Map.of("reduce", quantity))
                .retrieve()
                .toBodilessEntity()
                .block();
    }
}
