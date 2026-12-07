package com.lucas._primos.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

public record StoreConfigRequest(
        @NotNull(message = "O campo isOpen é obrigatório")
        @JsonProperty("isOpen")
        Boolean isOpen,

        @NotNull(message = "A taxa de entrega é obrigatória")
        @PositiveOrZero(message = "A taxa de entrega não pode ser negativa")
        BigDecimal deliveryFee
) {
}
