
package com.example.demo.service;

import com.example.demo.entity.DiningSession;
import com.example.demo.entity.DiningSessionStatus;
import com.example.demo.entity.DiningTable;
import com.example.demo.entity.OrderStatus;
import com.example.demo.repository.DiningSessionRepository;
import com.example.demo.repository.DiningTableRepository;
import com.example.demo.repository.OrderItemRepository;
import com.example.demo.repository.OrderRepository;
import com.example.demo.repository.PaymentRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DiningSessionServiceTest {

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

    @InjectMocks
    private DiningSessionService diningSessionService;

    private DiningTable table;

    @BeforeEach
    void setUp() {
        table = new DiningTable("T01", 2);
        table.setTableId(1L);
    }

    // =========================================
    // START SESSION TESTS
    // =========================================

    @Test
    void startSession_shouldAllowNewSessionAfterPreviousSessionCompleted() {

        DiningSession previousSession = new DiningSession();
        previousSession.setTableId(1L);
        previousSession.setStatus(DiningSessionStatus.COMPLETED);

        when(diningTableRepository.findById(1L))
                .thenReturn(Optional.of(table));

        when(diningSessionRepository.findAll())
                .thenReturn(List.of(previousSession));

        when(diningSessionRepository.save(any(DiningSession.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        DiningSession result =
                diningSessionService.startSession(1L, 2);

        assertEquals(DiningSessionStatus.ACTIVE, result.getStatus());
        assertEquals(1L, result.getTableId());
        assertEquals(2, result.getGuestCount());
        assertNotNull(result.getStartedAt());

        assertEquals("OCCUPIED", table.getStatus());

        verify(diningSessionRepository).save(any(DiningSession.class));
        verify(diningTableRepository).save(table);
    }

    @Test
    void startSession_shouldRejectOccupiedTable() {

        table.setStatus("OCCUPIED");

        when(diningTableRepository.findById(1L))
                .thenReturn(Optional.of(table));

        assertThrows(
                IllegalArgumentException.class,
                () -> diningSessionService.startSession(1L, 2)
        );

        verify(diningSessionRepository, never())
                .save(any(DiningSession.class));
    }

    @Test
    void startSession_shouldRejectGuestCountExceedingCapacity() {

        when(diningTableRepository.findById(1L))
                .thenReturn(Optional.of(table));

        assertThrows(
                IllegalArgumentException.class,
                () -> diningSessionService.startSession(1L, 3)
        );

        verify(diningSessionRepository, never())
                .save(any(DiningSession.class));
    }

    @Test
    void startSession_shouldRejectExistingActiveSession() {

        DiningSession existingSession = new DiningSession();
        existingSession.setTableId(1L);
        existingSession.setStatus(DiningSessionStatus.ACTIVE);

        when(diningTableRepository.findById(1L))
                .thenReturn(Optional.of(table));

        when(diningSessionRepository.findAll())
                .thenReturn(List.of(existingSession));

        assertThrows(
                IllegalArgumentException.class,
                () -> diningSessionService.startSession(1L, 2)
        );

        verify(diningSessionRepository, never())
                .save(any(DiningSession.class));

        verify(diningTableRepository, never())
                .save(any(DiningTable.class));
    }

    // =========================================
    // END SESSION TESTS
    // =========================================

    @Test
    void endSession_shouldRejectWhenPaymentIsNotCompleted() {

        DiningSession session = new DiningSession();
        session.setTableId(1L);
        session.setStatus(DiningSessionStatus.ACTIVE);

        when(diningSessionRepository.findById(1L))
                .thenReturn(Optional.of(session));

        when(paymentRepository.existsByDiningSessionAndPaymentStatus(
                session, "COMPLETED"))
                .thenReturn(false);
        when(orderRepository.existsByDiningSession_SessionIdAndStatusIn(
                1L, List.of(OrderStatus.PENDING, OrderStatus.PREPARING)))
                .thenReturn(false);
        when(orderItemRepository.calculateTotalAmount(
                1L, OrderStatus.CANCELLED))
                .thenReturn(new BigDecimal("250.00"));

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> diningSessionService.endSession(1L)
        );

        assertEquals("Payment must be completed before checkout", exception.getMessage());

        assertEquals(DiningSessionStatus.ACTIVE, session.getStatus());
        assertNull(session.getEndedAt());

        verify(paymentRepository)
                .existsByDiningSessionAndPaymentStatus(session, "COMPLETED");

        verify(diningTableRepository, never())
                .save(any(DiningTable.class));

        verify(diningSessionRepository, never())
                .save(any(DiningSession.class));
    }

    @Test
    void endSession_shouldAllowEmptySessionWithoutPayment() {
        DiningSession session = new DiningSession();
        session.setTableId(1L);
        session.setStatus(DiningSessionStatus.ACTIVE);
        table.setStatus("OCCUPIED");

        when(diningSessionRepository.findById(1L))
                .thenReturn(Optional.of(session));
        when(orderRepository.existsByDiningSession_SessionIdAndStatusIn(
                1L, List.of(OrderStatus.PENDING, OrderStatus.PREPARING)))
                .thenReturn(false);
        when(orderItemRepository.calculateTotalAmount(
                1L, OrderStatus.CANCELLED))
                .thenReturn(BigDecimal.ZERO);
        when(diningTableRepository.findById(1L))
                .thenReturn(Optional.of(table));
        when(diningSessionRepository.save(session)).thenReturn(session);

        DiningSession result = diningSessionService.endSession(1L);

        assertEquals(DiningSessionStatus.COMPLETED, result.getStatus());
        assertNotNull(result.getEndedAt());
        assertEquals("AVAILABLE", table.getStatus());
        verify(paymentRepository, never())
                .existsByDiningSessionAndPaymentStatus(any(), any());
    }

    @Test
    void endSession_shouldRejectUnfinishedOrdersEvenWhenAmountIsZero() {
        DiningSession session = new DiningSession();
        session.setTableId(1L);
        session.setStatus(DiningSessionStatus.ACTIVE);

        when(diningSessionRepository.findById(1L))
                .thenReturn(Optional.of(session));
        when(orderRepository.existsByDiningSession_SessionIdAndStatusIn(
                1L, List.of(OrderStatus.PENDING, OrderStatus.PREPARING)))
                .thenReturn(true);

        assertThrows(IllegalArgumentException.class,
                () -> diningSessionService.endSession(1L));

        assertEquals(DiningSessionStatus.ACTIVE, session.getStatus());
        assertNull(session.getEndedAt());
        verifyNoInteractions(orderItemRepository);
        verify(diningTableRepository, never()).save(any(DiningTable.class));
    }

    @Test
    void endSession_shouldRejectAlreadyCompletedSession() {

        DiningSession session = new DiningSession();
        session.setTableId(1L);
        session.setStatus(DiningSessionStatus.COMPLETED);

        when(diningSessionRepository.findById(1L))
                .thenReturn(Optional.of(session));

        assertThrows(
                IllegalArgumentException.class,
                () -> diningSessionService.endSession(1L)
        );

        verifyNoInteractions(paymentRepository);

        verify(diningTableRepository, never())
                .save(any(DiningTable.class));
    }
}
