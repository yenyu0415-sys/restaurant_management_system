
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
class DiningServiceTest {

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

    // =========================================
    // END SESSION TEST
    // =========================================

    @Test
    void endSession_WhenPaymentDoesNotExist_ShouldThrowException() {

        // Given
        Long sessionId = 1L;
        Long tableId = 10L;

        DiningSession session = new DiningSession();
        session.setTableId(tableId);
        session.setStatus(DiningSessionStatus.ACTIVE);

        when(diningSessionRepository.findById(sessionId))
                .thenReturn(Optional.of(session));

        when(orderRepository.existsByDiningSession_SessionIdAndStatusIn(
                sessionId, List.of(OrderStatus.PENDING, OrderStatus.PREPARING)))
                .thenReturn(false);
        when(orderItemRepository.calculateTotalAmount(
                sessionId, OrderStatus.CANCELLED))
                .thenReturn(new BigDecimal("250.00"));

        // Updated: Check completed payment
        when(paymentRepository.existsByDiningSessionAndPaymentStatus(
                session, "COMPLETED"))
                .thenReturn(false);

        // When & Then
        IllegalArgumentException exception =
                assertThrows(
                        IllegalArgumentException.class,
                        () -> diningSessionService.endSession(sessionId)
                );

        assertEquals(
                "Payment must be completed before checkout",
                exception.getMessage()
        );

        // Session must remain unchanged
        assertEquals(DiningSessionStatus.ACTIVE, session.getStatus());
        assertNull(session.getEndedAt());

        // Verify payment check
        verify(paymentRepository)
                .existsByDiningSessionAndPaymentStatus(session, "COMPLETED");

        // Table must not be accessed or changed
        verify(diningTableRepository, never()).findById(tableId);
        verify(diningTableRepository, never()).save(any());

        // Session must not be saved
        verify(diningSessionRepository, never()).save(any());
    }

    // =========================================
    // START SESSION TEST
    // =========================================

    @Test
    void startSession_WhenPreviousSessionIsCompleted_ShouldCreateNewSession() {

        // Given
        Long tableId = 10L;

        DiningTable table = new DiningTable("T10", 4);
        table.setStatus("AVAILABLE");

        when(diningTableRepository.findById(tableId))
                .thenReturn(Optional.of(table));

        when(diningSessionRepository.findAll())
                .thenReturn(java.util.Collections.emptyList());

        DiningSession newSession = new DiningSession();
        newSession.setTableId(tableId);
        newSession.setGuestCount(2);
        newSession.setStatus(DiningSessionStatus.ACTIVE);

        when(diningSessionRepository.save(any(DiningSession.class)))
                .thenReturn(newSession);

        when(diningTableRepository.save(any(DiningTable.class)))
                .thenReturn(table);

        // When
        DiningSession result =
                diningSessionService.startSession(tableId, 2);

        // Then
        assertNotNull(result);
        assertEquals(tableId, result.getTableId());
        assertEquals(2, result.getGuestCount());
        assertEquals(DiningSessionStatus.ACTIVE, result.getStatus());

        assertEquals("OCCUPIED", table.getStatus());

        verify(diningSessionRepository).save(any(DiningSession.class));
        verify(diningTableRepository).save(table);
    }
}
