package com.lucas._primos.service;

import com.lucas._primos.domain.Order;
import com.lucas._primos.domain.OrderItem;
import com.lucas._primos.domain.OrderStatus;
import com.lucas._primos.domain.Product;
import com.lucas._primos.domain.StoreConfig;
import com.lucas._primos.dto.OrderItemRequest;
import com.lucas._primos.dto.OrderRequest;
import com.lucas._primos.dto.OrderResponse;
import com.lucas._primos.dto.OrderSummaryResponse;
import com.lucas._primos.exception.BusinessException;
import com.lucas._primos.exception.ResourceNotFoundException;
import com.lucas._primos.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductService productService;
    private final StoreConfigService storeConfigService;

    @Transactional(readOnly = true)
    public List<OrderResponse> findAll(OrderStatus status, Integer limit) {
        if (limit != null && limit <= 0) {
            throw new BusinessException("O parâmetro limit deve ser maior que zero");
        }
        List<Order> orders = status != null
                ? orderRepository.findByStatusOrderByCreatedAtDesc(status)
                : orderRepository.findAllByOrderByCreatedAtDesc();
        var stream = orders.stream();
        if (limit != null) {
            stream = stream.limit(limit);
        }
        return stream.map(OrderResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse findById(Long id) {
        return OrderResponse.from(getEntityById(id));
    }

    @Transactional(readOnly = true)
    public OrderSummaryResponse getSummary() {
        List<Order> allOrders = orderRepository.findAll();
        LocalDateTime startOfToday = LocalDate.now().atStartOfDay();

        long totalOrders = allOrders.size();
        long pendingOrders = countByStatus(allOrders, OrderStatus.PENDING);
        long confirmedOrders = countByStatus(allOrders, OrderStatus.CONFIRMED);
        long deliveredOrders = countByStatus(allOrders, OrderStatus.DELIVERED);
        long canceledOrders = countByStatus(allOrders, OrderStatus.CANCELED);

        BigDecimal totalRevenue = allOrders.stream()
                .filter(order -> order.getStatus() != OrderStatus.CANCELED)
                .map(Order::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal deliveredRevenue = allOrders.stream()
                .filter(order -> order.getStatus() == OrderStatus.DELIVERED)
                .map(Order::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long todayOrders = allOrders.stream()
                .filter(order -> order.getCreatedAt() != null && !order.getCreatedAt().isBefore(startOfToday))
                .count();

        BigDecimal todayRevenue = allOrders.stream()
                .filter(order -> order.getStatus() != OrderStatus.CANCELED)
                .filter(order -> order.getCreatedAt() != null && !order.getCreatedAt().isBefore(startOfToday))
                .map(Order::getTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new OrderSummaryResponse(
                totalOrders,
                pendingOrders,
                confirmedOrders,
                deliveredOrders,
                canceledOrders,
                totalRevenue,
                deliveredRevenue,
                todayOrders,
                todayRevenue
        );
    }

    private long countByStatus(List<Order> orders, OrderStatus status) {
        return orders.stream()
                .filter(order -> order.getStatus() == status)
                .count();
    }

    @Transactional
    public OrderResponse create(OrderRequest request) {
        StoreConfig storeConfig = storeConfigService.getOrCreateEntity();
        if (!storeConfig.isOpen()) {
            throw new BusinessException("A loja está fechada no momento e não aceita novos pedidos");
        }

        Order order = new Order();
        order.setCustomerName(request.customerName().trim());
        order.setCustomerPhone(request.customerPhone().trim());
        order.setAddress(request.address().trim());
        order.setPaymentMethod(request.paymentMethod());
        order.setStatus(OrderStatus.PENDING);

        for (OrderItemRequest itemRequest : request.items()) {
            Product product = productService.getEntityById(itemRequest.productId());
            if (!product.isAvailable()) {
                throw new BusinessException("Produto indisponível: " + product.getName());
            }

            OrderItem item = new OrderItem();
            item.setProduct(product);
            item.setQuantity(itemRequest.quantity());
            item.setUnitPrice(product.getPrice());
            order.addItem(item);
        }

        order.calculateTotal(storeConfig.getDeliveryFee());
        Order savedOrder = orderRepository.save(order);
        return OrderResponse.from(savedOrder);
    }

    @Transactional
    public OrderResponse updateStatus(Long id, OrderStatus newStatus) {
        Order order = getEntityById(id);

        if (order.getStatus() == OrderStatus.DELIVERED || order.getStatus() == OrderStatus.CANCELED) {
            throw new BusinessException("Não é possível alterar o status de um pedido já finalizado ou cancelado");
        }

        order.setStatus(newStatus);
        return OrderResponse.from(orderRepository.save(order));
    }

    private Order getEntityById(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido não encontrado com id: " + id));
    }
}
