package com.lucas._primos.dto;

import jakarta.validation.constraints.NotNull;

public record ProductAvailabilityRequest(
        @NotNull(message = "O campo available é obrigatório")
        Boolean available
) {
}
