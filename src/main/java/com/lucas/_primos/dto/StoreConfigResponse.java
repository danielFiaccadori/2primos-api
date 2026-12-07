package com.lucas._primos.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.lucas._primos.domain.StoreConfig;

import java.math.BigDecimal;

public record StoreConfigResponse(
        Long id,
        @JsonProperty("isOpen") boolean isOpen,
        BigDecimal deliveryFee
) {
    public static StoreConfigResponse from(StoreConfig config) {
        return new StoreConfigResponse(
                config.getId(),
                config.isOpen(),
                config.getDeliveryFee()
        );
    }
}
