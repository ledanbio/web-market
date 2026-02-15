package com.webshop.product.controller;

import com.webshop.product.dto.ProductDto;
import com.webshop.product.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService service;

    @GetMapping
    public Page<ProductDto> getAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "id") String sortBy) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortBy));
        return service.findAll(pageable);
    }

    @GetMapping("/search")
    public Page<ProductDto> search(
            @RequestParam String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size);
        return service.search(q, pageable);
    }

    @GetMapping("/category/{categoryId}")
    public List<ProductDto> getByCategory(@PathVariable Long categoryId) {
        return service.findByCategory(categoryId);
    }

    @GetMapping("/{id}")
    public ProductDto getById(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping
    public ResponseEntity<ProductDto> create(@RequestBody Map<String, Object> body) {
        ProductDto created = service.create(
                (String) body.get("name"),
                (String) body.get("description"),
                new BigDecimal(body.get("price").toString()),
                ((Number) body.get("stock")).intValue(),
                (String) body.get("imageUrl"),
                body.get("categoryId") != null ? ((Number) body.get("categoryId")).longValue() : null
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    public ProductDto update(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        return service.update(
                id,
                (String) body.get("name"),
                (String) body.get("description"),
                body.get("price") != null ? new BigDecimal(body.get("price").toString()) : null,
                body.get("stock") != null ? ((Number) body.get("stock")).intValue() : null,
                (String) body.get("imageUrl"),
                body.get("categoryId") != null ? ((Number) body.get("categoryId")).longValue() : null
        );
    }

    @PatchMapping("/{id}/stock")
    public ProductDto reduceStock(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        int quantity = ((Number) body.get("reduce")).intValue();
        service.reduceStock(id, quantity);
        return service.findById(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
