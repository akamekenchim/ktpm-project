package com.bluemoon.bluemoon_backend.controller;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.bluemoon.bluemoon_backend.dto.payment.AddPaymentRequest;
import com.bluemoon.bluemoon_backend.dto.payment.PaymentResponse;
import com.bluemoon.bluemoon_backend.service.PaymentService;

import jakarta.validation.Valid;

@RestController
public class PaymentController {
    private final PaymentService service;
    public PaymentController(PaymentService ps){
        this.service = ps;
    }

    @PostMapping ("/api/payments")
    public ResponseEntity<PaymentResponse> add(@Valid @RequestBody AddPaymentRequest req, Authentication auth){
        return ResponseEntity.status(HttpStatus.CREATED).body(service.add(req, auth.getName()));
    }

    @GetMapping ("/api/payments/receipt/{no}")
    @PreAuthorize("hasRole('ADMIN') or @householdAccess.canViewReceipt(#receiptNo, authentication)")
    public ResponseEntity<PaymentResponse> getByReceipt(@PathVariable("no") String receiptNo){
        return ResponseEntity.ok(service.getByReceipt(receiptNo));
    }

    @GetMapping ("/api/payments")
    public ResponseEntity<List<PaymentResponse>> getBetween(
            @RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam("to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to){
        return ResponseEntity.ok(service.getBetween(from, to));
    }

    @GetMapping ("/api/charges/{id}/payments")
    @PreAuthorize("hasRole('ADMIN') or @householdAccess.canViewCharge(#chargeId, authentication)")
    public ResponseEntity<List<PaymentResponse>> getByCharge(@PathVariable("id") int chargeId){
        return ResponseEntity.ok(service.getByCharge(chargeId));
    }

    @GetMapping ("/api/households/{id}/payments")
    @PreAuthorize("hasRole('ADMIN') or @householdAccess.canViewHousehold(#householdId, authentication)")
    public ResponseEntity<List<PaymentResponse>> getByHousehold(@PathVariable("id") int householdId){
        return ResponseEntity.ok(service.getByHousehold(householdId));
    }
}
