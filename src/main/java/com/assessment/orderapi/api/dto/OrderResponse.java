package com.assessment.orderapi.api.dto;

import com.assessment.orderapi.domain.OrderStatus;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record OrderResponse(
        UUID orderId,
        String customerId,
        List<OrderItemResponse> items,
        OrderStatus status,
        BigDecimal totalAmount
) {
}
