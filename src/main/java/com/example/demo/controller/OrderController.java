
package com.example.demo.controller;

import com.example.demo.dto.CreateOrderRequest;
import com.example.demo.dto.OrderResponse;
import com.example.demo.dto.UpdateOrderItemQuantityRequest;
import com.example.demo.entity.Order;
import com.example.demo.entity.OrderItem;
import com.example.demo.entity.OrderStatus;
import com.example.demo.service.OrderService;
import com.example.demo.service.OrderItemService;

import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/orders")
public class OrderController {

    private final OrderService orderService;
    private final OrderItemService orderItemService;

    public OrderController(
            OrderService orderService,
            OrderItemService orderItemService) {

        this.orderService = orderService;
        this.orderItemService = orderItemService;
    }

    @GetMapping
    public List<OrderResponse> getAllOrders() {
        return orderService.getAllOrders();
    }

    @GetMapping("/{id}")
    public OrderResponse getOrderById(@PathVariable Long id) {
        return orderService.getOrderById(id);
    }

    @PostMapping
    public Order createOrder(
            @Valid @RequestBody CreateOrderRequest request,
            Authentication authentication) {
        request.setEmployeeId(Long.parseLong(authentication.getName()));
        return orderService.createOrder(request);
    }

    @PatchMapping("/{id}/status")
    public Order updateOrderStatus(
            @PathVariable Long id,
            @RequestParam OrderStatus status) {
        return orderService.updateOrderStatus(id, status);
    }

    @PatchMapping("/{id}/cancel")
    public Order cancelOrder(@PathVariable Long id) {
        return orderService.cancelOrder(id);
    }

    @PatchMapping("/items/{orderItemId}/cancel")
    public OrderItem cancelOrderItem(
            @PathVariable Long orderItemId,
            @RequestParam Integer quantity) {

        return orderItemService.cancelOrderItem(
                orderItemId,
                quantity
        );
    }

    @PostMapping("/{id}/items")
    public OrderItem addOrderItem(
            @PathVariable Long id,
            @Valid @RequestBody com.example.demo.dto.OrderItemRequest request) {
        return orderItemService.addOrderItem(id, request);
    }

    @PatchMapping("/{id}/items/{orderItemId}")
    public OrderItem updateOrderItemQuantity(
            @PathVariable Long id,
            @PathVariable Long orderItemId,
            @Valid @RequestBody UpdateOrderItemQuantityRequest request) {
        return orderItemService.updateOrderItemQuantity(
                id,
                orderItemId,
                request.getQuantity());
    }

    @GetMapping("/session/{sessionId}")
    public List<OrderResponse> getOrdersBySessionId(
            @PathVariable Long sessionId) {
        return orderService.getOrdersBySessionId(sessionId);
    }

    @DeleteMapping("/{id}")
    public void deleteOrder(@PathVariable Long id) {
        orderService.deleteOrder(id);
    }
}
