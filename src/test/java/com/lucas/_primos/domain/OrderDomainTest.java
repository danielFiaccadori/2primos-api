package com.lucas._primos.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class OrderDomainTest {

    @Test
    void orderItemGetSubtotalShouldMultiplyUnitPriceByQuantity() {
        OrderItem item = new OrderItem();
        item.setQuantity(3);
        item.setUnitPrice(new BigDecimal("19.90"));

        assertThat(item.getSubtotal()).isEqualByComparingTo("59.70");
    }

    @Test
    void orderItemGetSubtotalShouldReturnZeroWhenFieldsAreNull() {
        OrderItem item = new OrderItem();
        assertThat(item.getSubtotal()).isEqualByComparingTo("0.00");

        item.setQuantity(2);
        assertThat(item.getSubtotal()).isEqualByComparingTo("0.00");
    }

    @Test
    void orderCalculateTotalShouldSumAllItemSubtotals() {
        Product burger = new Product();
        burger.setName("X-Burger");
        burger.setPrice(new BigDecimal("25.00"));

        Product soda = new Product();
        soda.setName("Refrigerante");
        soda.setPrice(new BigDecimal("7.50"));

        OrderItem item1 = new OrderItem();
        item1.setProduct(burger);
        item1.setQuantity(2);
        item1.setUnitPrice(burger.getPrice());

        OrderItem item2 = new OrderItem();
        item2.setProduct(soda);
        item2.setQuantity(3);
        item2.setUnitPrice(soda.getPrice());

        Order order = new Order();
        order.setCustomerName("Maria");
        order.setCustomerPhone("11999999999");
        order.setAddress("Rua A, 123");
        order.setPaymentMethod(PaymentMethod.PIX);
        order.addItem(item1);
        order.addItem(item2);

        order.calculateTotal();

        assertThat(order.getTotal()).isEqualByComparingTo("72.50");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING);
        assertThat(item1.getOrder()).isSameAs(order);
        assertThat(item2.getOrder()).isSameAs(order);
    }

    @Test
    void orderCalculateTotalWithDeliveryFeeShouldIncludeFee() {
        OrderItem item = new OrderItem();
        item.setQuantity(1);
        item.setUnitPrice(new BigDecimal("30.00"));

        Order order = new Order();
        order.addItem(item);

        order.calculateTotal(new BigDecimal("5.50"));

        assertThat(order.getTotal()).isEqualByComparingTo("35.50");
    }

    @Test
    void storeConfigDefaultsShouldBeOpenWithZeroDeliveryFee() {
        StoreConfig config = new StoreConfig();

        assertThat(config.isOpen()).isTrue();
        assertThat(config.getDeliveryFee()).isEqualByComparingTo("0.00");
    }
}
