package com.example.demo;

import com.example.demo.dto.CreateOrderRequest;
import com.example.demo.dto.OrderItemRequest;
import com.example.demo.entity.DiningSession;
import com.example.demo.entity.DiningSessionStatus;
import com.example.demo.entity.DiningTable;
import com.example.demo.entity.Employee;
import com.example.demo.entity.Menu;
import com.example.demo.entity.Order;
import com.example.demo.entity.OrderItem;
import com.example.demo.entity.OrderStatus;
import com.example.demo.entity.Payment;
import com.example.demo.repository.DiningTableRepository;
import com.example.demo.repository.EmployeeRepository;
import com.example.demo.repository.MenuRepositoryJPA;
import com.example.demo.repository.OrderItemRepository;
import com.example.demo.repository.PaymentRepository;
import com.example.demo.service.DiningSessionService;
import com.example.demo.service.OrderService;
import com.example.demo.service.PaymentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

@SpringBootTest
@ActiveProfiles("test")
class RestaurantOrderPaymentFlowIntegrationTest {

    @Autowired
    private DiningSessionService diningSessionService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private PaymentService paymentService;

    @Autowired
    private DiningTableRepository diningTableRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private MenuRepositoryJPA menuRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    @Test
    void shouldCreateOrderCompletePaymentAndReleaseTable() {
        String uniqueId = UUID.randomUUID().toString();
        DiningTable table = diningTableRepository.saveAndFlush(
                new DiningTable("FLOW-" + uniqueId, 4));
        DiningSession session = diningSessionService.startSession(
                table.getTableId(), 2);

        Employee employee = new Employee();
        employee.setEmployeeName("Workflow Tester");
        employee.setUsername("workflow-" + uniqueId);
        employee.setPassword("test-password");
        employee.setRole("STAFF");
        employee.setCreatedAt(LocalDateTime.now());
        employee = employeeRepository.saveAndFlush(employee);

        Menu noodle = menuRepository.saveAndFlush(
                new Menu("Workflow Noodle " + uniqueId, 250, "TEST"));
        Menu tea = menuRepository.saveAndFlush(
                new Menu("Workflow Tea " + uniqueId, 50, "TEST"));

        CreateOrderRequest request = new CreateOrderRequest();
        request.setSessionId(session.getSessionId());
        request.setEmployeeId(employee.getEmployeeId());
        request.setItems(List.of(
                orderItem(noodle.getId(), 2),
                orderItem(tea.getId(), 1)));

        Order order = orderService.createOrder(request);
        assertEquals(OrderStatus.PENDING, order.getStatus());

        List<OrderItem> savedItems = orderItemRepository
                .findByOrder_OrderId(order.getOrderId());
        assertEquals(2, savedItems.size());
        assertEquals(new BigDecimal("550.00"), savedItems.stream()
                .map(item -> item.getUnitPrice().multiply(
                        BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add));

        orderService.updateOrderStatus(order.getOrderId(), OrderStatus.PREPARING);
        orderService.updateOrderStatus(order.getOrderId(), OrderStatus.COMPLETED);

        Payment payment = paymentService.createPayment(
                session.getSessionId(), "CASH");
        assertNotNull(payment.getPaymentId());
        assertEquals(1L, paymentRepository.countByDiningSession(session));
        Payment persistedPayment = paymentRepository.findById(payment.getPaymentId())
                .orElseThrow();
        assertEquals(new BigDecimal("550.00"), persistedPayment.getAmount());
        assertEquals("CASH", persistedPayment.getPaymentMethod());
        assertEquals("COMPLETED", persistedPayment.getPaymentStatus());
        assertNotNull(persistedPayment.getPaidAt());
        assertEquals(session.getSessionId(),
                persistedPayment.getDiningSession().getSessionId());

        DiningSession paidSession = diningSessionService
                .getSessionById(session.getSessionId());
        assertEquals(DiningSessionStatus.ACTIVE, paidSession.getStatus());
        assertNull(paidSession.getEndedAt());
        assertEquals("OCCUPIED", diningTableRepository
                .findById(table.getTableId()).orElseThrow().getStatus());

        diningSessionService.endSession(session.getSessionId());
        DiningSession completedSession = diningSessionService
                .getSessionById(session.getSessionId());
        assertEquals(DiningSessionStatus.COMPLETED, completedSession.getStatus());
        assertNotNull(completedSession.getEndedAt());
        assertEquals("AVAILABLE", diningTableRepository
                .findById(table.getTableId()).orElseThrow().getStatus());
    }

    private OrderItemRequest orderItem(Long menuId, int quantity) {
        OrderItemRequest item = new OrderItemRequest();
        item.setMenuId(menuId);
        item.setQuantity(quantity);
        return item;
    }
}
