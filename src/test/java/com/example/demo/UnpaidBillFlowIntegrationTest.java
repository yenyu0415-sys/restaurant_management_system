package com.example.demo;

import com.example.demo.entity.DiningSession;
import com.example.demo.entity.DiningSessionStatus;
import com.example.demo.entity.DiningTable;
import com.example.demo.entity.Employee;
import com.example.demo.entity.Menu;
import com.example.demo.entity.Order;
import com.example.demo.entity.OrderItem;
import com.example.demo.entity.OrderStatus;
import com.example.demo.entity.UnpaidBill;
import com.example.demo.repository.DiningSessionRepository;
import com.example.demo.repository.DiningTableRepository;
import com.example.demo.repository.EmployeeRepository;
import com.example.demo.repository.MenuRepositoryJPA;
import com.example.demo.repository.OrderItemRepository;
import com.example.demo.repository.OrderRepository;
import com.example.demo.repository.UnpaidBillRepository;
import com.example.demo.service.DiningSessionService;
import com.example.demo.service.UnpaidBillService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Run this test in IntelliJ to simulate an unpaid party leaving and the next
 * party starting at the same table.
 */
@SpringBootTest
@ActiveProfiles("test")
class UnpaidBillFlowIntegrationTest {

    @Autowired
    private DiningSessionService diningSessionService;

    @Autowired
    private UnpaidBillService unpaidBillService;

    @Autowired
    private DiningTableRepository diningTableRepository;

    @Autowired
    private DiningSessionRepository diningSessionRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private MenuRepositoryJPA menuRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderItemRepository orderItemRepository;

    @Autowired
    private UnpaidBillRepository unpaidBillRepository;

    @Test
    void unpaidDepartureReleasesTableAndAllowsNextParty() {
        String uniqueId = UUID.randomUUID().toString();

        DiningTable table = diningTableRepository.saveAndFlush(
                new DiningTable("UNPAID-" + uniqueId, 4));

        // First party sits; the system marks the table OCCUPIED.
        DiningSession firstSession = diningSessionService.startSession(
                table.getTableId(), 2);
        assertEquals("OCCUPIED", findTable(table.getTableId()).getStatus());

        // The table must stay blocked until staff registers departure.
        assertThrows(IllegalArgumentException.class,
                () -> diningSessionService.startSession(table.getTableId(), 1));

        Employee employee = new Employee();
        employee.setEmployeeName("Unpaid Flow Tester");
        employee.setUsername("unpaid-" + uniqueId);
        employee.setPassword("test-password");
        employee.setRole("STAFF");
        employee.setCreatedAt(LocalDateTime.now());
        employee = employeeRepository.saveAndFlush(employee);

        Menu menu = menuRepository.saveAndFlush(
                new Menu("Unpaid Flow Meal", 250, "TEST"));

        Order order = new Order(LocalDateTime.now());
        order.setDiningSession(firstSession);
        order.setEmployee(employee);
        order.setStatus(OrderStatus.COMPLETED);
        order = orderRepository.saveAndFlush(order);

        OrderItem item = new OrderItem();
        item.setOrder(order);
        item.setMenu(menu);
        item.setQuantity(2);
        item.setCancelledQuantity(0);
        item.setUnitPrice(new BigDecimal("250.00"));
        orderItemRepository.saveAndFlush(item);

        // Staff clicks "未付款離席・登記欠款".
        UnpaidBill bill = unpaidBillService.createUnpaidBill(
                firstSession.getSessionId());

        assertEquals(new BigDecimal("500.00"), bill.getAmount());
        assertEquals("UNPAID", bill.getStatus());
        assertTrue(unpaidBillRepository.existsByDiningSession_SessionId(
                firstSession.getSessionId()));
        assertEquals(DiningSessionStatus.COMPLETED,
                findSession(firstSession.getSessionId()).getStatus());
        assertEquals("AVAILABLE", findTable(table.getTableId()).getStatus());

        // A new party can now start at the same physical table.
        DiningSession nextSession = diningSessionService.startSession(
                table.getTableId(), 1);
        assertNotEquals(firstSession.getSessionId(), nextSession.getSessionId());
        assertEquals(DiningSessionStatus.ACTIVE, nextSession.getStatus());
        assertEquals("OCCUPIED", findTable(table.getTableId()).getStatus());
        assertEquals("UNPAID", unpaidBillRepository.findById(bill.getBillId())
                .orElseThrow().getStatus());
    }

    private DiningTable findTable(Long tableId) {
        return diningTableRepository.findById(tableId).orElseThrow();
    }

    private DiningSession findSession(Long sessionId) {
        return diningSessionRepository.findById(sessionId).orElseThrow();
    }
}
