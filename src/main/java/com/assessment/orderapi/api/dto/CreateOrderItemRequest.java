package com.assessment.orderapi.api.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record CreateOrderItemRequest(
        @NotBlank String sku,
        @Positive int quantity,
        @NotNull @DecimalMin(value = "0.0", inclusive = false, message = "Unit price must be positive") BigDecimal unitPrice
) {
}
