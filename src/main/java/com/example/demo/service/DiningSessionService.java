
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

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class DiningSessionService {

    private final DiningSessionRepository diningSessionRepository;
    private final DiningTableRepository diningTableRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final PaymentRepository paymentRepository;

    // Constructor Injection
    public DiningSessionService(
            DiningSessionRepository diningSessionRepository,
            DiningTableRepository diningTableRepository,
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            PaymentRepository paymentRepository) {

        this.diningSessionRepository = diningSessionRepository;
        this.diningTableRepository = diningTableRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.paymentRepository = paymentRepository;
    }

    // ========================================
    // GET ALL DINING SESSIONS
    // ========================================

    @Transactional(readOnly = true)
    public List<DiningSession> getAllSessions() {

        return diningSessionRepository.findAll();
    }

    // ========================================
    // GET DINING SESSION BY ID
    // ========================================

    @Transactional(readOnly = true)
    public DiningSession getSessionById(Long id) {

        return diningSessionRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Dining session not found: " + id
                        )
                );
    }

    // ========================================
    // GET ACTIVE SESSION BY TABLE ID
    // ========================================

    @Transactional(readOnly = true)
    public DiningSession getActiveSessionByTableId(Long tableId) {

        return diningSessionRepository
                .findByTableIdAndStatus(
                        tableId,
                        DiningSessionStatus.ACTIVE
                )
                .orElseThrow(() ->
                        new RuntimeException(
                                "No active session found for table: " + tableId
                        )
                );
    }

    // ========================================
    // START DINING SESSION
    // ========================================

    @Transactional
    public DiningSession startSession(Long tableId, Integer guestCount) {

        // 1. Validate guest count
        if (guestCount == null || guestCount <= 0) {

            throw new IllegalArgumentException(
                    "Guest count must be greater than zero"
            );
        }

        // 2. Find table
        DiningTable table = diningTableRepository.findById(tableId)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Table not found: " + tableId
                        )
                );

        // 3. Check table availability
        if (!"AVAILABLE".equals(table.getStatus())) {

            throw new IllegalArgumentException(
                    "Table is not available"
            );
        }

        // 4. Check table capacity
        if (guestCount > table.getCapacity()) {

            throw new IllegalArgumentException(
                    "Guest count exceeds table capacity"
            );
        }

        // 5. Check existing active session
        boolean hasActiveSession =
                diningSessionRepository.findAll().stream()
                        .anyMatch(session ->
                                session.getTableId().equals(tableId)
                                        && session.getStatus()
                                        == DiningSessionStatus.ACTIVE
                        );

        if (hasActiveSession) {

            throw new IllegalArgumentException(
                    "Table already has an active session"
            );
        }

        // 6. Create new dining session
        DiningSession session = new DiningSession();

        session.setTableId(tableId);
        session.setGuestCount(guestCount);
        session.setStartedAt(LocalDateTime.now());
        session.setStatus(DiningSessionStatus.ACTIVE);

        DiningSession savedSession =
                diningSessionRepository.save(session);

        // 7. Update table status
        table.setStatus("OCCUPIED");

        diningTableRepository.save(table);

        return savedSession;
    }

    // ========================================
    // BACKWARD COMPATIBILITY
    // ========================================

    public DiningSession startSession(Long tableId) {

        return startSession(tableId, 1);
    }

    // ========================================
    // END DINING SESSION
    // STAFF CHECKOUT
    // ========================================

    @Transactional
    public DiningSession endSession(Long id) {

        // 1. Find dining session
        DiningSession session = getSessionById(id);

        // 2. Check active session
        if (session.getStatus() != DiningSessionStatus.ACTIVE) {

            throw new IllegalArgumentException(
                    "Dining session is not active"
            );
        }

        // 3. Unfinished orders must be resolved before checkout.
        boolean hasUnfinishedOrders =
                orderRepository.existsByDiningSession_SessionIdAndStatusIn(
                        id,
                        List.of(OrderStatus.PENDING, OrderStatus.PREPARING)
                );

        if (hasUnfinishedOrders) {
            throw new IllegalArgumentException(
                    "Unfinished orders exist. Please check orders first");
        }

        // Empty sessions (or sessions with fully cancelled orders) have no
        // amount to collect, so staff can confirm departure without payment.
        BigDecimal totalAmount = orderItemRepository.calculateTotalAmount(
                id,
                OrderStatus.CANCELLED
        );
        boolean hasAmountDue = totalAmount != null
                && totalAmount.compareTo(BigDecimal.ZERO) > 0;

        // A positive amount still requires completed payment before checkout.
        boolean paymentCompleted = !hasAmountDue
                || paymentRepository.existsByDiningSessionAndPaymentStatus(
                        session,
                        "COMPLETED"
                );

        if (!paymentCompleted) {

            throw new IllegalArgumentException(
                    "Payment must be completed before checkout"
            );
        }

        // 4. Find dining table
        DiningTable table =
                diningTableRepository.findById(session.getTableId())
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Table not found"
                                )
                        );

        // 5. Verify table status
        if (!"OCCUPIED".equals(table.getStatus())) {

            throw new IllegalArgumentException(
                    "Dining table is not occupied"
            );
        }

        // 6. Complete dining session
        session.setEndedAt(LocalDateTime.now());
        session.setStatus(DiningSessionStatus.COMPLETED);

        // 7. Release dining table
        table.setStatus("AVAILABLE");

        // 8. Save changes
        diningTableRepository.save(table);

        return diningSessionRepository.save(session);
    }
}
