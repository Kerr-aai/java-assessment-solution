package com.assessment.orderapi.service;

import com.assessment.orderapi.api.dto.CreateOrderItemRequest;
import com.assessment.orderapi.api.dto.CreateOrderRequest;
import com.assessment.orderapi.api.dto.OrderItemResponse;
import com.assessment.orderapi.api.dto.OrderResponse;
import com.assessment.orderapi.domain.Order;
import com.assessment.orderapi.domain.OrderItem;
import com.assessment.orderapi.domain.OrderStatus;
import com.assessment.orderapi.exception.BadRequestException;
import com.assessment.orderapi.exception.ConflictException;
import com.assessment.orderapi.exception.NotFoundException;
import com.assessment.orderapi.repository.OrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class OrderServiceImpl implements OrderService {
    private static final Logger log = LoggerFactory.getLogger(OrderServiceImpl.class);

    private final OrderRepository orderRepository;

    public OrderServiceImpl(OrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Override
    public OrderResponse createOrder(CreateOrderRequest request) {
        List<OrderItem> items = request.items().stream()
                .map(this::toOrderItem)
                .toList();

        BigDecimal total = items.stream()
                .map(item -> item.unitPrice().multiply(BigDecimal.valueOf(item.quantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Order order = new Order(
                UUID.randomUUID(),
                request.customerId(),
                items,
                total,
                OrderStatus.CREATED
        );

        orderRepository.save(order);
        return toResponse(order);
    }

    @Override
    public OrderResponse checkoutOrder(UUID orderId, String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new BadRequestException("Idempotency-Key header is required");
        }

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new NotFoundException("Order not found"));

        synchronized (order) {
            if (order.getStatus() == OrderStatus.CHECKED_OUT) {
                if (idempotencyKey.equals(order.getCheckoutIdempotencyKey())) {
                    return toResponse(order);
                }
                throw new ConflictException("Order already checked out with a different idempotency key");
            }

            order.setStatus(OrderStatus.CHECKED_OUT);
            order.setCheckoutIdempotencyKey(idempotencyKey);
            orderRepository.save(order);
        }

        log.info("Checked out order {} with idempotency key {}", orderId, idempotencyKey);
        return toResponse(order);
    }

    @Override
    public OrderResponse getOrder(UUID orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new NotFoundException("Order not found"));
        return toResponse(order);
    }

    private OrderItem toOrderItem(CreateOrderItemRequest dto) {
        return new OrderItem(dto.sku(), dto.quantity(), dto.unitPrice());
    }

    private OrderResponse toResponse(Order order) {
        List<OrderItemResponse> items = order.getItems().stream()
                .map(item -> new OrderItemResponse(item.sku(), item.quantity(), item.unitPrice()))
                .toList();

        return new OrderResponse(
                order.getOrderId(),
                order.getCustomerId(),
                items,
                order.getStatus(),
                order.getTotalAmount()
        );
    }
}
