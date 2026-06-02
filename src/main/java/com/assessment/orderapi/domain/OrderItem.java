package com.assessment.orderapi.domain;

import java.math.BigDecimal;

public record OrderItem(
        String sku,
        int quantity,
        BigDecimal unitPrice
) {
}
