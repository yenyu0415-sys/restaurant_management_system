
package com.example.demo.controller;

import com.example.demo.entity.UnpaidBill;
import com.example.demo.service.UnpaidBillService;

import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/unpaid-bills")
public class UnpaidBillController {

    private final UnpaidBillService unpaidBillService;

    public UnpaidBillController(
            UnpaidBillService unpaidBillService) {

        this.unpaidBillService = unpaidBillService;
    }

    // ========================================
    // GET ALL UNPAID BILLS
    // ========================================

    @GetMapping
    public List<UnpaidBill> getAllUnpaidBills() {

        return unpaidBillService.getAllUnpaidBills();
    }

    // ========================================
    // CREATE UNPAID BILL AND RELEASE TABLE
    // ========================================

    @PostMapping
    public UnpaidBill createUnpaidBill(
            @RequestParam Long sessionId) {

        return unpaidBillService.createUnpaidBill(sessionId);
    }

    // ========================================
    // RECEIVE UNPAID BILL PAYMENT
    // ========================================

    @PatchMapping("/{billId}/pay")
    public UnpaidBill payUnpaidBill(
            @PathVariable Long billId,
            @RequestParam String paymentMethod) {

        return unpaidBillService.payUnpaidBill(
                billId,
                paymentMethod
        );
    }
}
