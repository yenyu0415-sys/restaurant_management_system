
package com.example.demo.service;

import com.example.demo.entity.Order;
import com.example.demo.entity.OrderItem;
import com.example.demo.entity.OrderStatus;
import com.example.demo.entity.Menu;
import com.example.demo.repository.MenuRepositoryJPA;
import com.example.demo.dto.OrderItemRequest;
import com.example.demo.repository.OrderItemRepository;
import com.example.demo.repository.OrderRepository;
import com.example.demo.repository.PaymentRepository;
import com.example.demo.exception.ResourceNotFoundException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class OrderItemService {

    private final OrderItemRepository orderItemRepository;
    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final MenuRepositoryJPA menuRepository;

    public OrderItemService(
            OrderItemRepository orderItemRepository,
            OrderRepository orderRepository,
            PaymentRepository paymentRepository,
            MenuRepositoryJPA menuRepository) {

        this.orderItemRepository = orderItemRepository;
        this.orderRepository = orderRepository;
        this.paymentRepository = paymentRepository;
        this.menuRepository = menuRepository;
    }

    @Transactional
    public OrderItem addOrderItem(Long orderId, OrderItemRequest request) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Order not found: " + orderId));

        if (order.getStatus() != OrderStatus.PENDING
                && order.getStatus() != OrderStatus.PREPARING) {
            throw new IllegalArgumentException(
                    "Only PENDING or PREPARING orders can be modified");
        }

        if (paymentRepository.existsByDiningSession(order.getDiningSession())) {
            throw new IllegalArgumentException("Paid orders cannot be modified");
        }

        if (request.getQuantity() == null || request.getQuantity() <= 0) {
            throw new IllegalArgumentException("Quantity must be greater than zero");
        }

        Menu menu = menuRepository.findById(request.getMenuId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Menu not found: " + request.getMenuId()));

        if (!menu.isActive()) {
            throw new IllegalArgumentException(
                    "Menu is inactive: " + menu.getMenuName());
        }

        OrderItem item = new OrderItem();
        item.setOrder(order);
        item.setMenu(menu);
        item.setQuantity(request.getQuantity());
        item.setCancelledQuantity(0);
        item.setUnitPrice(BigDecimal.valueOf(menu.getPrice()));

        return orderItemRepository.save(item);
    }

    @Transactional
    public OrderItem updateOrderItemQuantity(
            Long orderId,
            Long orderItemId,
            Integer quantity) {

        if (quantity == null || quantity <= 0) {
            throw new IllegalArgumentException(
                    "Quantity must be greater than zero");
        }

        OrderItem orderItem = getOrderItemById(orderItemId);
        Order order = orderItem.getOrder();

        if (order == null || !orderId.equals(order.getOrderId())) {
            throw new IllegalArgumentException(
                    "Order item does not belong to this order");
        }

        if (order.getStatus() != OrderStatus.PENDING
                && order.getStatus() != OrderStatus.PREPARING) {
            throw new IllegalArgumentException(
                    "Only PENDING or PREPARING orders can be modified");
        }

        if (paymentRepository.existsByDiningSession(
                order.getDiningSession())) {
            throw new IllegalArgumentException(
                    "Paid orders cannot be modified");
        }

        if (quantity <= orderItem.getCancelledQuantity()) {
            throw new IllegalArgumentException(
                    "Quantity must exceed the cancelled quantity");
        }

        orderItem.setQuantity(quantity);
        return orderItemRepository.save(orderItem);
    }

    // Save Order Item
    public OrderItem saveOrderItem(OrderItem orderItem) {
        return orderItemRepository.save(orderItem);
    }

    // Get All Order Items
    public List<OrderItem> getAllOrderItems() {
        return orderItemRepository.findAll();
    }

    // Get Order Item By ID
    public OrderItem getOrderItemById(Long id) {
        return orderItemRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "OrderItem not found: " + id));
    }

    // Delete Order Item
    @Transactional
    public void deleteOrderItem(Long id) {

        OrderItem orderItem = getOrderItemById(id);
        Order order = orderItem.getOrder();

        if (order.getStatus() != OrderStatus.PENDING
                && order.getStatus() != OrderStatus.PREPARING) {
            throw new IllegalArgumentException(
                    "Only PENDING or PREPARING order items can be deleted");
        }

        if (paymentRepository.existsByDiningSession(
                order.getDiningSession())) {
            throw new IllegalArgumentException(
                    "Paid order items cannot be deleted");
        }

        if (orderItem.getRemainingQuantity() != orderItem.getQuantity()) {
            throw new IllegalArgumentException(
                    "Partially cancelled items cannot be deleted; cancel the remaining quantity instead");
        }

        orderItemRepository.delete(orderItem);
    }

    // Cancel Specific Order Item Quantity
    @Transactional
    public OrderItem cancelOrderItem(
            Long id,
            Integer cancelQuantity) {

        if (cancelQuantity == null || cancelQuantity <= 0) {
            throw new IllegalArgumentException(
                    "Cancel quantity must be greater than zero");
        }

        OrderItem orderItem = getOrderItemById(id);
        Order order = orderItem.getOrder();

        if (order.getStatus() != OrderStatus.PENDING
                && order.getStatus() != OrderStatus.PREPARING) {
            throw new IllegalArgumentException(
                    "Only PENDING or PREPARING orders can be modified");
        }

        if (paymentRepository.existsByDiningSession(
                order.getDiningSession())) {
            throw new IllegalArgumentException(
                    "Paid orders cannot be cancelled");
        }

        int remaining = orderItem.getRemainingQuantity();

        if (cancelQuantity > remaining) {
            throw new IllegalArgumentException(
                    "Cancel quantity exceeds remaining quantity");
        }

        orderItem.setCancelledQuantity(
                orderItem.getCancelledQuantity() + cancelQuantity);

        return orderItemRepository.save(orderItem);
    }

    // Calculate Total Amount
    public BigDecimal getTotalAmount(Long sessionId) {
        return orderItemRepository.calculateTotalAmount(
                sessionId,
                OrderStatus.CANCELLED);
    }

    // Get Order By ID
    @Transactional(readOnly = true)
    public Order getOrderById(Long orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Order not found: " + orderId));
    }
}
