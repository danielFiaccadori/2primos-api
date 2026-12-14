package com.lucas._primos.dto;

import java.math.BigDecimal;

public record OrderSummaryResponse(
        long totalOrders,
        long pendingOrders,
        long confirmedOrders,
        long deliveredOrders,
        long canceledOrders,
        BigDecimal totalRevenue,
        BigDecimal deliveredRevenue,
        long todayOrders,
        BigDecimal todayRevenue
) {
}
