
package com.example.demo.service;

import com.example.demo.entity.Order;
import com.example.demo.entity.OrderItem;
import com.example.demo.entity.OrderStatus;

import com.example.demo.repository.OrderItemRepository;
import com.example.demo.repository.OrderRepository;
import com.example.demo.repository.PaymentRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class OrderItemService {

    private final OrderItemRepository orderItemRepository;
    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;

    public OrderItemService(
            OrderItemRepository orderItemRepository,
            OrderRepository orderRepository,
            PaymentRepository paymentRepository) {

        this.orderItemRepository = orderItemRepository;
        this.orderRepository = orderRepository;
        this.paymentRepository = paymentRepository;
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
                        new RuntimeException(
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
                OrderStatus.CANCELLED
        );
    }

    // Get Order By ID
    @Transactional(readOnly = true)
    public Order getOrderById(Long orderId) {

        return orderRepository.findById(orderId)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Order not found: " + orderId));
    }
}
