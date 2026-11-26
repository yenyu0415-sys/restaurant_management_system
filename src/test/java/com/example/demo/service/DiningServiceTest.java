
package com.example.demo.service;

import com.example.demo.entity.DiningSession;
import com.example.demo.entity.DiningSessionStatus;
import com.example.demo.entity.DiningTable;
import com.example.demo.repository.DiningSessionRepository;
import com.example.demo.repository.DiningTableRepository;
import com.example.demo.repository.PaymentRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DiningSessionServiceTest {

    @Mock
    private DiningSessionRepository diningSessionRepository;

    @Mock
    private DiningTableRepository diningTableRepository;

    @Mock
    private PaymentRepository paymentRepository;

    @InjectMocks
    private DiningSessionService diningSessionService;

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

        when(paymentRepository.existsByDiningSession(session))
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

        // 세션과 테이블이 변경되지 않아야 함
        assertEquals(DiningSessionStatus.ACTIVE, session.getStatus());
        assertNull(session.getEndedAt());

        // 테이블 조회 및 변경이 일어나지 않아야 함
        verify(diningTableRepository, never()).findById(tableId);
        verify(diningTableRepository, never()).save(any());

        // 세션 저장도 발생하면 안 됨
        verify(diningSessionRepository, never()).save(any());
    }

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
