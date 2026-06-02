package com.assessment.orderapi.service;

import com.assessment.orderapi.api.dto.CreateOrderRequest;
import com.assessment.orderapi.api.dto.OrderResponse;

import java.util.UUID;

public interface OrderService {
    OrderResponse createOrder(CreateOrderRequest request);

    OrderResponse checkoutOrder(UUID orderId, String idempotencyKey);

    OrderResponse getOrder(UUID orderId);
}
