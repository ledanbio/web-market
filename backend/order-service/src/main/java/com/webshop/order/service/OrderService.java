package com.webshop.order.service;

import com.webshop.order.client.ProductClient;
import com.webshop.order.client.UserClient;
import com.webshop.order.dto.OrderDto;
import com.webshop.order.dto.OrderItemDto;
import com.webshop.order.dto.ProductDto;
import com.webshop.order.entity.Order;
import com.webshop.order.entity.OrderItem;
import com.webshop.order.exception.ResourceNotFoundException;
import com.webshop.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository repository;
    private final UserClient userClient;
    private final ProductClient productClient;

    public Page<OrderDto> findByUserId(Long userId, Pageable pageable) {
        return repository.findByUserIdOrderByCreatedAtDesc(userId, pageable).map(this::toDto);
    }

    public OrderDto findById(Long id) {
        return toDto(getById(id));
    }

    @Transactional
    public OrderDto create(Long userId, List<OrderItemDto> items, String shippingAddress) {
        userClient.validateUser(userId);

        Order order = Order.builder()
                .userId(userId)
                .status(Order.OrderStatus.PENDING)
                .shippingAddress(shippingAddress)
                .createdAt(LocalDateTime.now())
                .totalAmount(BigDecimal.ZERO)
                .items(new ArrayList<>())
                .build();

        BigDecimal total = BigDecimal.ZERO;
        for (OrderItemDto dto : items) {
            ProductDto product = productClient.getProduct(dto.getProductId());
            if (product.getStock() < dto.getQuantity()) {
                throw new IllegalArgumentException("Insufficient stock for product: " + product.getName());
            }

            BigDecimal itemTotal = product.getPrice().multiply(BigDecimal.valueOf(dto.getQuantity()));
            total = total.add(itemTotal);

            OrderItem item = OrderItem.builder()
                    .order(order)
                    .productId(product.getId())
                    .productName(product.getName())
                    .quantity(dto.getQuantity())
                    .unitPrice(product.getPrice())
                    .build();
            order.getItems().add(item);

            productClient.reduceStock(product.getId(), dto.getQuantity());
        }
        order.setTotalAmount(total);

        return toDto(repository.save(order));
    }

    @Transactional
    public OrderDto updateStatus(Long id, Order.OrderStatus status) {
        Order order = getById(id);
        order.setStatus(status);
        return toDto(repository.save(order));
    }

    private Order getById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + id));
    }

    private OrderDto toDto(Order o) {
        List<OrderItemDto> itemDtos = o.getItems().stream()
                .map(i -> OrderItemDto.builder()
                        .productId(i.getProductId())
                        .productName(i.getProductName())
                        .quantity(i.getQuantity())
                        .unitPrice(i.getUnitPrice())
                        .build())
                .toList();

        return OrderDto.builder()
                .id(o.getId())
                .userId(o.getUserId())
                .items(itemDtos)
                .totalAmount(o.getTotalAmount())
                .status(o.getStatus())
                .shippingAddress(o.getShippingAddress())
                .createdAt(o.getCreatedAt())
                .build();
    }
}
