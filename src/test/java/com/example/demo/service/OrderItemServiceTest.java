package com.example.demo.service;

import com.example.demo.entity.DiningSession;
import com.example.demo.entity.Order;
import com.example.demo.entity.OrderItem;
import com.example.demo.entity.OrderStatus;
import com.example.demo.repository.MenuRepositoryJPA;
import com.example.demo.repository.OrderItemRepository;
import com.example.demo.repository.OrderRepository;
import com.example.demo.repository.PaymentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderItemServiceTest {

    @Mock
    private OrderItemRepository orderItemRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private MenuRepositoryJPA menuRepository;

    @InjectMocks
    private OrderItemService orderItemService;

    @Test
    void updateOrderItemQuantity_updatesQuantityForPendingOrder() {
        OrderItem item = createOrderItem(1L, OrderStatus.PENDING, 2, 0);
        when(orderItemRepository.findById(10L)).thenReturn(Optional.of(item));
        when(paymentRepository.existsByDiningSession(item.getOrder().getDiningSession()))
                .thenReturn(false);
        when(orderItemRepository.save(item)).thenReturn(item);

        OrderItem result = orderItemService.updateOrderItemQuantity(1L, 10L, 3);

        assertEquals(3, result.getQuantity());
        assertEquals(3, result.getRemainingQuantity());
        verify(orderItemRepository).save(item);
    }

    @Test
    void updateOrderItemQuantity_rejectsItemFromAnotherOrder() {
        OrderItem item = createOrderItem(2L, OrderStatus.PENDING, 2, 0);
        when(orderItemRepository.findById(10L)).thenReturn(Optional.of(item));

        assertThrows(IllegalArgumentException.class,
                () -> orderItemService.updateOrderItemQuantity(1L, 10L, 3));

        verify(orderItemRepository, never()).save(item);
    }

    @Test
    void updateOrderItemQuantity_rejectsPaidOrder() {
        OrderItem item = createOrderItem(1L, OrderStatus.PENDING, 2, 0);
        when(orderItemRepository.findById(10L)).thenReturn(Optional.of(item));
        when(paymentRepository.existsByDiningSession(item.getOrder().getDiningSession()))
                .thenReturn(true);

        assertThrows(IllegalArgumentException.class,
                () -> orderItemService.updateOrderItemQuantity(1L, 10L, 3));

        verify(orderItemRepository, never()).save(item);
    }

    @Test
    void updateOrderItemQuantity_cannotReduceBelowCancelledQuantity() {
        OrderItem item = createOrderItem(1L, OrderStatus.PENDING, 3, 2);
        when(orderItemRepository.findById(10L)).thenReturn(Optional.of(item));
        when(paymentRepository.existsByDiningSession(item.getOrder().getDiningSession()))
                .thenReturn(false);

        assertThrows(IllegalArgumentException.class,
                () -> orderItemService.updateOrderItemQuantity(1L, 10L, 2));

        verify(orderItemRepository, never()).save(item);
    }

    private OrderItem createOrderItem(
            Long orderId,
            OrderStatus status,
            int quantity,
            int cancelledQuantity) {

        DiningSession session = new DiningSession();
        session.setSessionId(5L);

        Order order = new Order();
        order.setOrderId(orderId);
        order.setStatus(status);
        order.setDiningSession(session);

        OrderItem item = new OrderItem();
        item.setOrderItemId(10L);
        item.setOrder(order);
        item.setQuantity(quantity);
        item.setCancelledQuantity(cancelledQuantity);
        return item;
    }
}
