package com.lucas._primos.dto;

import com.lucas._primos.domain.PaymentMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record OrderRequest(
        @NotBlank(message = "O nome é obrigatório")
        String customerName,

        @NotBlank(message = "O número de telefone é obrigatório")
        String customerPhone,

        @NotBlank(message = "O endereço é obrigatório")
        String address,

        @NotNull(message = "A forma de pagamento é obrigatória")
        PaymentMethod paymentMethod,

        @NotEmpty(message = "O pedido deve conter pelo menos um item")
        List<@Valid OrderItemRequest> items
) {
}
