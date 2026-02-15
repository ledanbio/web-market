package com.webshop.product.service;

import com.webshop.product.client.CategoryClient;
import com.webshop.product.dto.ProductDto;
import com.webshop.product.entity.Product;
import com.webshop.product.exception.ResourceNotFoundException;
import com.webshop.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository repository;
    private final CategoryClient categoryClient;

    public Page<ProductDto> findAll(Pageable pageable) {
        return repository.findByActiveTrue(pageable).map(this::toDto);
    }

    public ProductDto findById(Long id) {
        return toDto(getById(id));
    }

    public List<ProductDto> findByCategory(Long categoryId) {
        return repository.findByCategoryIdAndActiveTrue(categoryId).stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    public Page<ProductDto> search(String name, Pageable pageable) {
        return repository.findByNameContainingIgnoreCaseAndActiveTrue(name, pageable).map(this::toDto);
    }

    @Transactional
    public ProductDto create(String name, String description, BigDecimal price, Integer stock,
                             String imageUrl, Long categoryId) {
        String categoryName = null;
        if (categoryId != null) {
            try {
                categoryName = categoryClient.getCategory(categoryId).getName();
            } catch (Exception e) {
                throw new IllegalArgumentException("Category not found: " + categoryId);
            }
        }
        Product product = Product.builder()
                .name(name)
                .description(description)
                .price(price)
                .stock(stock)
                .imageUrl(imageUrl)
                .categoryId(categoryId)
                .categoryName(categoryName)
                .active(true)
                .build();
        return toDto(repository.save(product));
    }

    @Transactional
    public ProductDto update(Long id, String name, String description, BigDecimal price,
                            Integer stock, String imageUrl, Long categoryId) {
        Product product = getById(id);
        product.setName(name != null ? name : product.getName());
        product.setDescription(description != null ? description : product.getDescription());
        product.setPrice(price != null ? price : product.getPrice());
        product.setStock(stock != null ? stock : product.getStock());
        product.setImageUrl(imageUrl != null ? imageUrl : product.getImageUrl());
        if (categoryId != null) {
            product.setCategoryId(categoryId);
            try {
                product.setCategoryName(categoryClient.getCategory(categoryId).getName());
            } catch (Exception e) {
                throw new IllegalArgumentException("Category not found: " + categoryId);
            }
        }
        return toDto(repository.save(product));
    }

    @Transactional
    public void delete(Long id) {
        Product product = getById(id);
        product.setActive(false);
        repository.save(product);
    }

    @Transactional
    public void reduceStock(Long id, int quantity) {
        Product product = getById(id);
        if (product.getStock() < quantity) {
            throw new IllegalArgumentException("Insufficient stock for product: " + product.getName());
        }
        product.setStock(product.getStock() - quantity);
        repository.save(product);
    }

    public Product getById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + id));
    }

    private ProductDto toDto(Product p) {
        return ProductDto.builder()
                .id(p.getId())
                .name(p.getName())
                .description(p.getDescription())
                .price(p.getPrice())
                .stock(p.getStock())
                .imageUrl(p.getImageUrl())
                .categoryId(p.getCategoryId())
                .categoryName(p.getCategoryName())
                .active(p.getActive())
                .build();
    }
}
