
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

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class UnpaidBillService {

    private final UnpaidBillRepository unpaidBillRepository;
    private final DiningSessionRepository diningSessionRepository;
    private final DiningTableRepository diningTableRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final PaymentRepository paymentRepository;

    public UnpaidBillService(
            UnpaidBillRepository unpaidBillRepository,
            DiningSessionRepository diningSessionRepository,
            DiningTableRepository diningTableRepository,
            OrderRepository orderRepository,
            OrderItemRepository orderItemRepository,
            PaymentRepository paymentRepository) {

        this.unpaidBillRepository = unpaidBillRepository;
        this.diningSessionRepository = diningSessionRepository;
        this.diningTableRepository = diningTableRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.paymentRepository = paymentRepository;
    }

    // ========================================
    // GET ALL UNPAID BILLS
    // ========================================

    @Transactional(readOnly = true)
    public List<UnpaidBill> getAllUnpaidBills() {

        return unpaidBillRepository
                .findByStatusOrderByCreatedAtDesc("UNPAID");
    }

    // ========================================
    // REGISTER UNPAID BILL AND RELEASE TABLE
    // ========================================

    @Transactional
    public UnpaidBill createUnpaidBill(Long sessionId) {

        // 1. Find dining session
        DiningSession session = diningSessionRepository.findById(sessionId)
                .orElseThrow(() ->
                        new RuntimeException("Dining session not found"));

        // 2. Check active session
        if (session.getStatus() != DiningSessionStatus.ACTIVE) {
            throw new IllegalArgumentException(
                    "Dining session is not active");
        }

        // 3. Check duplicate unpaid bill
        if (unpaidBillRepository
                .existsByDiningSession_SessionId(sessionId)) {

            throw new IllegalArgumentException(
                    "Unpaid bill already exists");
        }

        // 4. Check existing payment
        if (paymentRepository.existsByDiningSession(session)) {
            throw new IllegalArgumentException(
                    "Payment already exists for this session");
        }

        // 5. Check unfinished orders
        boolean hasUnfinishedOrders =
                orderRepository
                        .existsByDiningSession_SessionIdAndStatusIn(
                                sessionId,
                                List.of(
                                        OrderStatus.PENDING,
                                        OrderStatus.PREPARING
                                )
                        );

        if (hasUnfinishedOrders) {
            throw new IllegalArgumentException(
                    "Unfinished orders exist. Please check orders first.");
        }

        // 6. Calculate unpaid amount
        BigDecimal totalAmount =
                orderItemRepository.calculateTotalAmount(
                        sessionId,
                        OrderStatus.CANCELLED
                );

        if (totalAmount == null
                || totalAmount.compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalArgumentException(
                    "Unpaid amount must be greater than zero");
        }

        // 7. Find dining table
        DiningTable table =
                diningTableRepository.findById(session.getTableId())
                        .orElseThrow(() ->
                                new RuntimeException("Dining table not found"));

        // 8. Check table status
        if (!"OCCUPIED".equals(table.getStatus())) {
            throw new IllegalArgumentException(
                    "Dining table is not occupied");
        }

        // 9. Create unpaid bill
        LocalDateTime now = LocalDateTime.now();

        UnpaidBill unpaidBill = new UnpaidBill();

        unpaidBill.setDiningSession(session);
        unpaidBill.setAmount(totalAmount);
        unpaidBill.setStatus("UNPAID");
        unpaidBill.setCreatedAt(now);

        // 10. Save unpaid bill first
        UnpaidBill savedBill =
                unpaidBillRepository.saveAndFlush(unpaidBill);

        // 11. Complete dining session
        session.setEndedAt(now);
        session.setStatus(DiningSessionStatus.COMPLETED);

        // 12. Release dining table
        table.setStatus("AVAILABLE");

        diningSessionRepository.save(session);
        diningTableRepository.save(table);

        return savedBill;
    }

    // ========================================
    // RECEIVE UNPAID BILL PAYMENT
    // ========================================

    @Transactional
    public UnpaidBill payUnpaidBill(
            Long billId,
            String paymentMethod) {

        // 1. Find unpaid bill
        UnpaidBill unpaidBill =
                unpaidBillRepository.findById(billId)
                        .orElseThrow(() ->
                                new RuntimeException("Unpaid bill not found"));

        // 2. Check bill status
        if (!"UNPAID".equals(unpaidBill.getStatus())) {
            throw new IllegalArgumentException(
                    "This bill has already been paid");
        }

        // 3. Validate payment method
        if (paymentMethod == null || paymentMethod.isBlank()) {
            throw new IllegalArgumentException(
                    "Invalid payment method");
        }

        paymentMethod = paymentMethod.trim().toUpperCase();

        if (!"CASH".equals(paymentMethod)
                && !"CARD".equals(paymentMethod)
                && !"MOBILE_PAY".equals(paymentMethod)) {

            throw new IllegalArgumentException(
                    "Invalid payment method");
        }

        // 4. Update unpaid bill
        unpaidBill.setStatus("PAID");
        unpaidBill.setPaymentMethod(paymentMethod);
        unpaidBill.setPaidAt(LocalDateTime.now());

        return unpaidBillRepository.save(unpaidBill);
    }
}
