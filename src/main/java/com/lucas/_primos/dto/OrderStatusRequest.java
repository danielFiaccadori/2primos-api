package com.lucas._primos.dto;

import com.lucas._primos.domain.OrderStatus;
import jakarta.validation.constraints.NotNull;

public record OrderStatusRequest(
        @NotNull(message = "O status é obrigatório")
        OrderStatus status
) {
}
