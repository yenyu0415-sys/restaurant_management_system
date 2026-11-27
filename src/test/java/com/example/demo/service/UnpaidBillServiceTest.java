
package com.example.demo.service;

import com.example.demo.entity.DiningSession;
import com.example.demo.entity.DiningSessionStatus;
import com.example.demo.entity.DiningTable;
import com.example.demo.entity.OrderStatus;
import com.example.demo.entity.UnpaidBill;

import com.example.demo.repository.DiningSessionRepository;
import com.example.demo.repository.DiningTableRepository;
import com.example.demo.repository.OrderRepository;
import com.example.demo.repository.OrderItemRepository;
import com.example.demo.repository.PaymentRepository;
import com.example.demo.repository.UnpaidBillRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UnpaidBillServiceTest {

    @Mock
    private UnpaidBillRepository unpaidBillRepository;

    @Mock
    private DiningSessionRepository diningSessionRepository;

    @Mock
    private DiningTableRepository diningTableRepository;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderItemRepository orderItemRepository;

    @Mock
    private PaymentRepository paymentRepository;

    private DiningTable diningTable;

    @InjectMocks
    private UnpaidBillService unpaidBillService;


    // ==========================================
    // CREATE UNPAID BILL TESTS
    // ==========================================

    // Test 1: Unpaid bill creation success
    @Test
    void createUnpaidBill_success() {

        DiningSession session = prepareSuccessfulUnpaidBill(1L);

        UnpaidBill result = unpaidBillService.createUnpaidBill(1L);

        assertNotNull(result);
        assertEquals(new BigDecimal("250.00"), result.getAmount());
        assertEquals("UNPAID", result.getStatus());
        assertNotNull(result.getCreatedAt());
        assertEquals(session, result.getDiningSession());

        assertEquals(
                DiningSessionStatus.COMPLETED,
                session.getStatus()
        );

        assertNotNull(session.getEndedAt());
        assertEquals("AVAILABLE", diningTable.getStatus(),
                "A registered unpaid bill must release the table for the next party");

        verify(unpaidBillRepository, times(1))
                .saveAndFlush(any(UnpaidBill.class));

        verify(diningSessionRepository, times(1))
                .save(session);

        verify(diningTableRepository, times(1))
                .save(any(DiningTable.class));
    }


    // Test 2: Dining session not found
    @Test
    void createUnpaidBill_sessionNotFound() {

        when(diningSessionRepository.findById(999L))
                .thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> unpaidBillService.createUnpaidBill(999L)
        );

        assertEquals(
                "Dining session not found",
                exception.getMessage()
        );

        verify(unpaidBillRepository, never())
                .saveAndFlush(any(UnpaidBill.class));
    }


    // Test 3: Dining session is not active
    @Test
    void createUnpaidBill_sessionNotActive() {

        DiningSession session = new DiningSession();
        session.setSessionId(1L);
        session.setStatus(DiningSessionStatus.COMPLETED);

        when(diningSessionRepository.findById(1L))
                .thenReturn(Optional.of(session));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> unpaidBillService.createUnpaidBill(1L)
        );

        assertEquals(
                "Dining session is not active",
                exception.getMessage()
        );

        verify(unpaidBillRepository, never())
                .saveAndFlush(any(UnpaidBill.class));
    }


    // Test 4: Duplicate unpaid bill
    @Test
    void createUnpaidBill_alreadyExists() {

        DiningSession session = new DiningSession();
        session.setSessionId(1L);
        session.setStatus(DiningSessionStatus.ACTIVE);

        when(diningSessionRepository.findById(1L))
                .thenReturn(Optional.of(session));

        when(unpaidBillRepository
                .existsByDiningSession_SessionId(1L))
                .thenReturn(true);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> unpaidBillService.createUnpaidBill(1L)
        );

        assertEquals(
                "Unpaid bill already exists",
                exception.getMessage()
        );

        verify(unpaidBillRepository, never())
                .saveAndFlush(any(UnpaidBill.class));
    }


    // Test 5: Payment already exists
    @Test
    void createUnpaidBill_paymentAlreadyExists() {

        DiningSession session = new DiningSession();
        session.setSessionId(1L);
        session.setStatus(DiningSessionStatus.ACTIVE);

        when(diningSessionRepository.findById(1L))
                .thenReturn(Optional.of(session));

        when(paymentRepository.existsByDiningSession(session))
                .thenReturn(true);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> unpaidBillService.createUnpaidBill(1L)
        );

        assertEquals(
                "Payment already exists for this session",
                exception.getMessage()
        );

        verify(unpaidBillRepository, never())
                .saveAndFlush(any(UnpaidBill.class));
    }


    // Test 6: Unfinished orders exist
    @Test
    void createUnpaidBill_unfinishedOrdersExist() {

        DiningSession session = new DiningSession();
        session.setSessionId(1L);
        session.setStatus(DiningSessionStatus.ACTIVE);

        when(diningSessionRepository.findById(1L))
                .thenReturn(Optional.of(session));

        when(orderRepository
                .existsByDiningSession_SessionIdAndStatusIn(
                        1L,
                        List.of(
                                OrderStatus.PENDING,
                                OrderStatus.PREPARING
                        )
                )).thenReturn(true);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> unpaidBillService.createUnpaidBill(1L)
        );

        assertEquals(
                "Unfinished orders exist. Please check orders first.",
                exception.getMessage()
        );

        verify(orderItemRepository, never())
                .calculateTotalAmount(
                        anyLong(),
                        any(OrderStatus.class)
                );

        verify(unpaidBillRepository, never())
                .saveAndFlush(any(UnpaidBill.class));
    }


    // Test 7: Zero unpaid amount
    @Test
    void createUnpaidBill_zeroAmount() {

        prepareUnpaidBillBeforeAmountCheck(1L);

        when(orderItemRepository.calculateTotalAmount(
                1L,
                OrderStatus.CANCELLED
        )).thenReturn(BigDecimal.ZERO);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> unpaidBillService.createUnpaidBill(1L)
        );

        assertEquals(
                "Unpaid amount must be greater than zero",
                exception.getMessage()
        );

        verify(unpaidBillRepository, never())
                .saveAndFlush(any(UnpaidBill.class));
    }


    // Test 8: Null unpaid amount
    @Test
    void createUnpaidBill_nullAmount() {

        prepareUnpaidBillBeforeAmountCheck(1L);

        when(orderItemRepository.calculateTotalAmount(
                1L,
                OrderStatus.CANCELLED
        )).thenReturn(null);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> unpaidBillService.createUnpaidBill(1L)
        );

        assertEquals(
                "Unpaid amount must be greater than zero",
                exception.getMessage()
        );

        verify(unpaidBillRepository, never())
                .saveAndFlush(any(UnpaidBill.class));
    }


    // Test 9: Dining table not found
    @Test
    void createUnpaidBill_diningTableNotFound() {

        DiningSession session = prepareUnpaidBillBeforeAmountCheck(1L);

        session.setTableId(1L);

        when(orderItemRepository.calculateTotalAmount(
                1L,
                OrderStatus.CANCELLED
        )).thenReturn(new BigDecimal("250.00"));

        when(diningTableRepository.findById(1L))
                .thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> unpaidBillService.createUnpaidBill(1L)
        );

        assertEquals(
                "Dining table not found",
                exception.getMessage()
        );

        verify(unpaidBillRepository, never())
                .saveAndFlush(any(UnpaidBill.class));
    }


    // Test 10: Dining table is not occupied
    @Test
    void createUnpaidBill_diningTableNotOccupied() {

        DiningSession session = prepareUnpaidBillBeforeAmountCheck(1L);

        session.setTableId(1L);

        DiningTable table = new DiningTable();
        table.setStatus("AVAILABLE");

        when(orderItemRepository.calculateTotalAmount(
                1L,
                OrderStatus.CANCELLED
        )).thenReturn(new BigDecimal("250.00"));

        when(diningTableRepository.findById(1L))
                .thenReturn(Optional.of(table));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> unpaidBillService.createUnpaidBill(1L)
        );

        assertEquals(
                "Dining table is not occupied",
                exception.getMessage()
        );

        verify(unpaidBillRepository, never())
                .saveAndFlush(any(UnpaidBill.class));

        assertEquals("AVAILABLE", table.getStatus());
    }


    // ==========================================
    // PAY UNPAID BILL TESTS
    // ==========================================

    // Test 11: Pay unpaid bill successfully
    @Test
    void payUnpaidBill_success() {

        UnpaidBill bill = prepareUnpaidBill(1L);

        when(unpaidBillRepository.findById(1L))
                .thenReturn(Optional.of(bill));

        when(unpaidBillRepository.save(any(UnpaidBill.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UnpaidBill result =
                unpaidBillService.payUnpaidBill(1L, "CASH");

        assertNotNull(result);
        assertEquals("PAID", result.getStatus());
        assertEquals("CASH", result.getPaymentMethod());
        assertNotNull(result.getPaidAt());

        verify(unpaidBillRepository, times(1))
                .save(bill);
    }


    // Test 12: Unpaid bill not found
    @Test
    void payUnpaidBill_notFound() {

        when(unpaidBillRepository.findById(999L))
                .thenReturn(Optional.empty());

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> unpaidBillService.payUnpaidBill(999L, "CASH")
        );

        assertEquals(
                "Unpaid bill not found",
                exception.getMessage()
        );

        verify(unpaidBillRepository, never())
                .save(any(UnpaidBill.class));
    }


    // Test 13: Bill already paid
    @Test
    void payUnpaidBill_alreadyPaid() {

        UnpaidBill bill = prepareUnpaidBill(1L);
        bill.setStatus("PAID");

        when(unpaidBillRepository.findById(1L))
                .thenReturn(Optional.of(bill));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> unpaidBillService.payUnpaidBill(1L, "CASH")
        );

        assertEquals(
                "This bill has already been paid",
                exception.getMessage()
        );

        verify(unpaidBillRepository, never())
                .save(any(UnpaidBill.class));
    }


    // Test 14: Invalid payment method
    @Test
    void payUnpaidBill_invalidPaymentMethod() {

        UnpaidBill bill = prepareUnpaidBill(1L);

        when(unpaidBillRepository.findById(1L))
                .thenReturn(Optional.of(bill));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> unpaidBillService.payUnpaidBill(1L, "BITCOIN")
        );

        assertEquals(
                "Invalid payment method",
                exception.getMessage()
        );

        verify(unpaidBillRepository, never())
                .save(any(UnpaidBill.class));
    }


    // Test 15: Empty payment method
    @Test
    void payUnpaidBill_emptyPaymentMethod() {

        UnpaidBill bill = prepareUnpaidBill(1L);

        when(unpaidBillRepository.findById(1L))
                .thenReturn(Optional.of(bill));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> unpaidBillService.payUnpaidBill(1L, "")
        );

        assertEquals(
                "Invalid payment method",
                exception.getMessage()
        );

        verify(unpaidBillRepository, never())
                .save(any(UnpaidBill.class));
    }


    // Test 16: Null payment method
    @Test
    void payUnpaidBill_nullPaymentMethod() {

        UnpaidBill bill = prepareUnpaidBill(1L);

        when(unpaidBillRepository.findById(1L))
                .thenReturn(Optional.of(bill));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> unpaidBillService.payUnpaidBill(1L, null)
        );

        assertEquals(
                "Invalid payment method",
                exception.getMessage()
        );

        verify(unpaidBillRepository, never())
                .save(any(UnpaidBill.class));
    }


    // Test 17: CARD payment success
    @Test
    void payUnpaidBill_cardSuccess() {

        UnpaidBill bill = prepareUnpaidBill(1L);

        when(unpaidBillRepository.findById(1L))
                .thenReturn(Optional.of(bill));

        when(unpaidBillRepository.save(any(UnpaidBill.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UnpaidBill result =
                unpaidBillService.payUnpaidBill(1L, "CARD");

        assertEquals("PAID", result.getStatus());
        assertEquals("CARD", result.getPaymentMethod());
    }


    // Test 18: MOBILE_PAY payment success
    @Test
    void payUnpaidBill_mobilePaySuccess() {

        UnpaidBill bill = prepareUnpaidBill(1L);

        when(unpaidBillRepository.findById(1L))
                .thenReturn(Optional.of(bill));

        when(unpaidBillRepository.save(any(UnpaidBill.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UnpaidBill result =
                unpaidBillService.payUnpaidBill(1L, "MOBILE_PAY");

        assertEquals("PAID", result.getStatus());
        assertEquals("MOBILE_PAY", result.getPaymentMethod());
    }


    // Test 19: Payment method with spaces and lowercase
    @Test
    void payUnpaidBill_paymentMethodWithSpaces() {

        UnpaidBill bill = prepareUnpaidBill(1L);

        when(unpaidBillRepository.findById(1L))
                .thenReturn(Optional.of(bill));

        when(unpaidBillRepository.save(any(UnpaidBill.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        UnpaidBill result =
                unpaidBillService.payUnpaidBill(1L, " cash ");

        assertEquals("PAID", result.getStatus());
        assertEquals("CASH", result.getPaymentMethod());
    }


    // ==========================================
    // GET UNPAID BILLS TESTS
    // ==========================================

    // Test 20: Get all unpaid bills
    @Test
    void getAllUnpaidBills_shouldReturnBills() {

        UnpaidBill bill = prepareUnpaidBill(1L);

        when(unpaidBillRepository
                .findByStatusOrderByCreatedAtDesc("UNPAID"))
                .thenReturn(List.of(bill));

        List<UnpaidBill> result =
                unpaidBillService.getAllUnpaidBills();

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("UNPAID", result.get(0).getStatus());
    }


    // Test 21: Get unpaid bills when empty
    @Test
    void getAllUnpaidBills_whenEmpty_shouldReturnEmptyList() {

        when(unpaidBillRepository
                .findByStatusOrderByCreatedAtDesc("UNPAID"))
                .thenReturn(List.of());

        List<UnpaidBill> result =
                unpaidBillService.getAllUnpaidBills();

        assertNotNull(result);
        assertTrue(result.isEmpty());
    }


    // ==========================================
    // HELPER METHODS
    // ==========================================

    private DiningSession prepareSuccessfulUnpaidBill(Long sessionId) {

        DiningSession session =
                prepareUnpaidBillBeforeAmountCheck(sessionId);

        session.setTableId(1L);

        diningTable = new DiningTable("T01", 2);
        diningTable.setStatus("OCCUPIED");

        when(orderItemRepository.calculateTotalAmount(
                sessionId,
                OrderStatus.CANCELLED
        )).thenReturn(new BigDecimal("250.00"));

        when(diningTableRepository.findById(1L))
                .thenReturn(Optional.of(diningTable));

        when(unpaidBillRepository.saveAndFlush(any(UnpaidBill.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        return session;
    }


    private DiningSession prepareUnpaidBillBeforeAmountCheck(
            Long sessionId) {

        DiningSession session = new DiningSession();
        session.setSessionId(sessionId);
        session.setTableId(1L);
        session.setStatus(DiningSessionStatus.ACTIVE);

        when(diningSessionRepository.findById(sessionId))
                .thenReturn(Optional.of(session));

        when(unpaidBillRepository
                .existsByDiningSession_SessionId(sessionId))
                .thenReturn(false);

        when(paymentRepository.existsByDiningSession(session))
                .thenReturn(false);

        when(orderRepository
                .existsByDiningSession_SessionIdAndStatusIn(
                        sessionId,
                        List.of(
                                OrderStatus.PENDING,
                                OrderStatus.PREPARING
                        )
                )).thenReturn(false);

        return session;
    }


    private UnpaidBill prepareUnpaidBill(Long billId) {

        DiningSession session = new DiningSession();
        session.setSessionId(1L);

        UnpaidBill bill = new UnpaidBill();
        bill.setBillId(billId);
        bill.setDiningSession(session);
        bill.setAmount(new BigDecimal("250.00"));
        bill.setStatus("UNPAID");
        bill.setCreatedAt(LocalDateTime.now());

        return bill;
    }

}
