package com.example.demo.repository;

import com.example.demo.entity.UnpaidBill;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UnpaidBillRepository
        extends JpaRepository<UnpaidBill, Long> {

    // Check whether an unpaid bill already exists for a session
    boolean existsByDiningSession_SessionId(Long sessionId);

    // Find an unpaid bill by session ID
    Optional<UnpaidBill> findByDiningSession_SessionId(Long sessionId);

    // Get all unpaid bills
    List<UnpaidBill> findByStatusOrderByCreatedAtDesc(String status);

    // Count unpaid bills
    long countByStatus(String status);
}
