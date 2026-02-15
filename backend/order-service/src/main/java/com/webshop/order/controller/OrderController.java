package com.webshop.order.controller;

import com.webshop.order.dto.OrderDto;
import com.webshop.order.dto.OrderItemDto;
import com.webshop.order.entity.Order;
import com.webshop.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService service;

    @GetMapping("/user/{userId}")
    public Page<OrderDto> getByUser(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size);
        return service.findByUserId(userId, pageable);
    }

    @GetMapping("/{id}")
    public OrderDto getById(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping
    public ResponseEntity<OrderDto> create(@RequestBody Map<String, Object> body) {
        Long userId = ((Number) body.get("userId")).longValue();
        String shippingAddress = (String) body.get("shippingAddress");

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> itemsRaw = (List<Map<String, Object>>) body.get("items");
        List<OrderItemDto> items = itemsRaw.stream()
                .map(m -> OrderItemDto.builder()
                        .productId(((Number) m.get("productId")).longValue())
                        .quantity(((Number) m.get("quantity")).intValue())
                        .build())
                .toList();

        OrderDto created = service.create(userId, items, shippingAddress);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PatchMapping("/{id}/status")
    public OrderDto updateStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        Order.OrderStatus status = Order.OrderStatus.valueOf(body.get("status"));
        return service.updateStatus(id, status);
    }
}
