package com.example.demo;

import com.example.demo.config.TestDatabaseSafetyInitializer;
import com.example.demo.entity.DiningSession;
import com.example.demo.entity.DiningSessionStatus;
import com.example.demo.entity.DiningTable;
import com.example.demo.entity.Employee;
import com.example.demo.entity.Menu;
import com.example.demo.entity.Order;
import com.example.demo.entity.OrderItem;
import com.example.demo.entity.OrderStatus;
import com.example.demo.entity.Payment;
import com.example.demo.repository.DiningSessionRepository;
import com.example.demo.repository.DiningTableRepository;
import com.example.demo.repository.EmployeeRepository;
import com.example.demo.repository.MenuRepositoryJPA;
import com.example.demo.repository.OrderItemRepository;
import com.example.demo.repository.OrderRepository;
import com.example.demo.repository.PaymentRepository;
import com.example.demo.service.PaymentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.env.MockPropertySource;
import org.springframework.core.env.SystemEnvironmentPropertySource;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@ActiveProfiles("test")
class PaymentRulesIntegrationTest {

    private static final String H2_DRIVER = "org.h2.Driver";
    private static final String MYSQL_URL =
            "jdbc:mysql://localhost:3306/restaurant_management_system";

    @Autowired
    private PaymentService paymentService;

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
    private PaymentRepository paymentRepository;

    @Test
    void databaseGuardRejectsMysqlEnvironmentOverride() {
        MockEnvironment environment = safeH2Environment();
        environment.getPropertySources().addFirst(
                new SystemEnvironmentPropertySource(
                        "testEnvironment",
                        Map.of("SPRING_DATASOURCE_URL", MYSQL_URL)));

        assertThrows(IllegalStateException.class,
                () -> TestDatabaseSafetyInitializer.validate(environment));
    }

    @Test
    void databaseGuardRejectsMysqlHikariUrlOverride() {
        MockEnvironment environment = safeH2Environment();
        environment.getPropertySources().addFirst(
                new MockPropertySource("testOverride")
                        .withProperty("spring.datasource.hikari.jdbc-url", MYSQL_URL));

        assertThrows(IllegalStateException.class,
                () -> TestDatabaseSafetyInitializer.validate(environment));
    }

    @Test
    void databaseGuardRejectsNonH2Driver() {
        MockEnvironment environment = safeH2Environment();
        environment.getPropertySources().addFirst(
                new MockPropertySource("testOverride")
                        .withProperty("spring.datasource.driver-class-name",
                                "com.mysql.cj.jdbc.Driver"));

        assertThrows(IllegalStateException.class,
                () -> TestDatabaseSafetyInitializer.validate(environment));
    }

    @Test
    void cancelledOrdersAreExcludedFromPayableTotal() {
        TestSession fixture = createSession();
        Menu cancelledMenu = saveMenu("Cancelled", 400);
        Menu payableMenu = saveMenu("Payable", 250);

        saveOrder(fixture, cancelledMenu, OrderStatus.CANCELLED, 1);
        saveOrder(fixture, payableMenu, OrderStatus.COMPLETED, 1);

        Payment payment = paymentService.createPayment(
                fixture.session().getSessionId(), "CASH");

        assertEquals(new BigDecimal("250.00"), payment.getAmount());
        assertEquals(1L, paymentRepository.countByDiningSession(fixture.session()));
    }

    @org.junit.jupiter.params.ParameterizedTest
    @org.junit.jupiter.params.provider.EnumSource(
            value = OrderStatus.class, names = {"PENDING", "PREPARING"})
    void unfinishedOrdersPreventPaymentWithoutCreatingPayment(
            OrderStatus unfinishedStatus) {
        TestSession fixture = createSession();
        Menu menu = saveMenu("Unfinished", 250);
        saveOrder(fixture, menu, unfinishedStatus, 1);

        assertThrows(IllegalArgumentException.class,
                () -> paymentService.createPayment(
                        fixture.session().getSessionId(), "CASH"));

        assertEquals(0L,
                paymentRepository.countByDiningSession(fixture.session()));
        assertEquals(DiningSessionStatus.ACTIVE,
                diningSessionRepository.findById(fixture.session().getSessionId())
                        .orElseThrow().getStatus());
        assertEquals("OCCUPIED",
                diningTableRepository.findById(fixture.table().getTableId())
                        .orElseThrow().getStatus());
    }

    private MockEnvironment safeH2Environment() {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles("test");
        return environment
                .withProperty("spring.datasource.url",
                        TestDatabaseSafetyInitializer.EXPECTED_H2_URL)
                .withProperty("spring.datasource.driver-class-name", H2_DRIVER);
    }

    private TestSession createSession() {
        String uniqueId = UUID.randomUUID().toString();

        DiningTable table = new DiningTable("RULES-" + uniqueId, 4);
        table.setStatus("OCCUPIED");
        table = diningTableRepository.saveAndFlush(table);

        DiningSession session = new DiningSession();
        session.setTableId(table.getTableId());
        session.setGuestCount(2);
        session.setStartedAt(LocalDateTime.now());
        session.setStatus(DiningSessionStatus.ACTIVE);
        session = diningSessionRepository.saveAndFlush(session);

        Employee employee = new Employee();
        employee.setEmployeeName("Rules Tester");
        employee.setUsername("rules-" + uniqueId);
        employee.setPassword("test-only-password");
        employee.setRole("STAFF");
        employee.setCreatedAt(LocalDateTime.now());
        employee = employeeRepository.saveAndFlush(employee);

        return new TestSession(table, session, employee);
    }

    private Menu saveMenu(String name, int price) {
        return menuRepository.saveAndFlush(
                new Menu(name + " " + UUID.randomUUID(), price, "TEST"));
    }

    private void saveOrder(
            TestSession fixture, Menu menu, OrderStatus status, int quantity) {
        Order order = new Order(LocalDateTime.now());
        order.setDiningSession(fixture.session());
        order.setEmployee(fixture.employee());
        order.setStatus(status);
        order = orderRepository.saveAndFlush(order);

        OrderItem item = new OrderItem();
        item.setOrder(order);
        item.setMenu(menu);
        item.setQuantity(quantity);
        item.setUnitPrice(BigDecimal.valueOf(menu.getPrice()));
        orderItemRepository.saveAndFlush(item);
    }

    private record TestSession(
            DiningTable table, DiningSession session, Employee employee) {
    }
}
