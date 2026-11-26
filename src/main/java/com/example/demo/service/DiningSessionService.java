
package com.example.demo.service;

import com.example.demo.entity.DiningSession;
import com.example.demo.entity.DiningSessionStatus;
import com.example.demo.entity.DiningTable;

import com.example.demo.repository.DiningSessionRepository;
import com.example.demo.repository.DiningTableRepository;
import com.example.demo.repository.PaymentRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class DiningSessionService {

    private final DiningSessionRepository diningSessionRepository;
    private final DiningTableRepository diningTableRepository;
    private final PaymentRepository paymentRepository;

    // Constructor Injection
    public DiningSessionService(
            DiningSessionRepository diningSessionRepository,
            DiningTableRepository diningTableRepository,
            PaymentRepository paymentRepository) {

        this.diningSessionRepository = diningSessionRepository;
        this.diningTableRepository = diningTableRepository;
        this.paymentRepository = paymentRepository;
    }

    // Get all dining sessions
    public List<DiningSession> getAllSessions() {
        return diningSessionRepository.findAll();
    }

    // Get dining session by ID
    public DiningSession getSessionById(Long id) {
        return diningSessionRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException(
                                "Dining session not found: " + id));
    }

    // Get active session by table ID
    public DiningSession getActiveSessionByTableId(Long tableId) {

        return diningSessionRepository
                .findByTableIdAndStatus(
                        tableId,
                        DiningSessionStatus.ACTIVE)
                .orElseThrow(() ->
                        new RuntimeException(
                                "No active session found for table: " + tableId
                        )
                );
    }

    // Start dining session
    @Transactional
    public DiningSession startSession(Long tableId, Integer guestCount) {

        // Validate guest count
        if (guestCount == null || guestCount <= 0) {
            throw new IllegalArgumentException(
                    "Guest count must be greater than zero");
        }

        // Find table
        DiningTable table = diningTableRepository.findById(tableId)
                .orElseThrow(() ->
                        new RuntimeException("Table not found: " + tableId));

        // Check table availability
        if (!"AVAILABLE".equals(table.getStatus())) {
            throw new IllegalArgumentException(
                    "Table is not available");
        }

        // Check table capacity
        if (guestCount > table.getCapacity()) {
            throw new IllegalArgumentException(
                    "Guest count exceeds table capacity");
        }

        // Check existing active session
        boolean hasActiveSession =
                diningSessionRepository.findAll().stream()
                        .anyMatch(session ->
                                session.getTableId().equals(tableId)
                                        && session.getStatus()
                                        == DiningSessionStatus.ACTIVE);

        if (hasActiveSession) {
            throw new IllegalArgumentException(
                    "Table already has an active session");
        }

        // Create new dining session
        DiningSession session = new DiningSession();

        session.setTableId(tableId);
        session.setGuestCount(guestCount);
        session.setStartedAt(LocalDateTime.now());
        session.setStatus(DiningSessionStatus.ACTIVE);

        DiningSession savedSession =
                diningSessionRepository.save(session);

        // Update table status
        table.setStatus("OCCUPIED");
        diningTableRepository.save(table);

        return savedSession;
    }

    // Backward compatibility with the previous method
    public DiningSession startSession(Long tableId) {
        return startSession(tableId, 1);
    }

    // End dining session - Staff checkout
    @Transactional
    public DiningSession endSession(Long id) {

        DiningSession session = getSessionById(id);

        // Check active session
        if (session.getStatus() != DiningSessionStatus.ACTIVE) {
            throw new IllegalArgumentException(
                    "Dining session is not active");
        }

        // Check whether payment has been completed
        boolean paymentCompleted =
                paymentRepository.existsByDiningSession(session);

        if (!paymentCompleted) {
            throw new IllegalArgumentException(
                    "Payment must be completed before checkout");
        }

        // Find table
        DiningTable table =
                diningTableRepository.findById(session.getTableId())
                        .orElseThrow(() ->
                                new RuntimeException("Table not found"));

        // End session
        session.setEndedAt(LocalDateTime.now());
        session.setStatus(DiningSessionStatus.COMPLETED);

        // Update table status
        table.setStatus("AVAILABLE");

        diningTableRepository.save(table);

        return diningSessionRepository.save(session);
    }
}
