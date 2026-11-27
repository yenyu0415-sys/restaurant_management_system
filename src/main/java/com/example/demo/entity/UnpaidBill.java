
package com.example.demo.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "unpaid_bills")
public class UnpaidBill {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "bill_id")
    private Long billId;

    // Original dining session
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id", nullable = false, unique = true)
    private DiningSession diningSession;

    // Unpaid amount
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    // UNPAID or PAID
    @Column(nullable = false, length = 20)
    private String status = "UNPAID";

    // Payment method is recorded when the bill is paid
    @Column(name = "payment_method", length = 30)
    private String paymentMethod;

    // Bill registration time
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    // Actual payment time
    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    public UnpaidBill() {
    }

    public Long getBillId() {
        return billId;
    }

    public void setBillId(Long billId) {
        this.billId = billId;
    }

    public DiningSession getDiningSession() {
        return diningSession;
    }

    public void setDiningSession(DiningSession diningSession) {
        this.diningSession = diningSession;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public void setPaidAt(LocalDateTime paidAt) {
        this.paidAt = paidAt;
    }
}
