package com.webshop.product.client;

import com.webshop.product.dto.CategoryDto;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

@Component
@RequiredArgsConstructor
public class CategoryClient {

    private final WebClient.Builder webClientBuilder;

    @Value("${category.service.url:http://localhost:8081}")
    private String categoryServiceUrl;

    public CategoryDto getCategory(Long id) {
        return webClientBuilder.build()
                .get()
                .uri(categoryServiceUrl + "/categories/" + id)
                .retrieve()
                .bodyToMono(CategoryDto.class)
                .block();
    }
}
