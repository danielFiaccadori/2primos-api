package com.lucas._primos.dto;

import com.lucas._primos.domain.Order;
import com.lucas._primos.domain.OrderStatus;
import com.lucas._primos.domain.PaymentMethod;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderResponse(
        Long id,
        String customerName,
        String customerPhone,
        String address,
        PaymentMethod paymentMethod,
        OrderStatus status,
        BigDecimal total,
        LocalDateTime createdAt,
        List<OrderItemResponse> items
) {
    public static OrderResponse from(Order order) {
        List<OrderItemResponse> itemResponses = order.getItems() == null
                ? List.of()
                : order.getItems().stream().map(OrderItemResponse::from).toList();

        return new OrderResponse(
                order.getId(),
                order.getCustomerName(),
                order.getCustomerPhone(),
                order.getAddress(),
                order.getPaymentMethod(),
                order.getStatus(),
                order.getTotal(),
                order.getCreatedAt(),
                itemResponses
        );
    }
}
