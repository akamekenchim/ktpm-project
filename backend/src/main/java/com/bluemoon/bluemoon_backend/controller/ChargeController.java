package com.bluemoon.bluemoon_backend.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.bluemoon.bluemoon_backend.dto.charge.AddManualChargeRequest;
import com.bluemoon.bluemoon_backend.dto.charge.ChargeResponse;
import com.bluemoon.bluemoon_backend.dto.charge.GenerateChargesRequest;
import com.bluemoon.bluemoon_backend.dto.charge.GenerateChargesResult;
import com.bluemoon.bluemoon_backend.dto.charge.UpdateChargeRequest;
import com.bluemoon.bluemoon_backend.service.ChargeService;

import jakarta.validation.Valid;

@RestController
public class ChargeController {
    private final ChargeService service;
    public ChargeController(ChargeService cs){
        this.service = cs;
    }

    @PostMapping ("/api/charges/generate")
    public ResponseEntity<GenerateChargesResult> generate(@Valid @RequestBody GenerateChargesRequest req,
            Authentication auth){
        return ResponseEntity.ok(service.generate(req, auth.getName()));
    }

    @PostMapping ("/api/charges")
    public ResponseEntity<ChargeResponse> addManual(@Valid @RequestBody AddManualChargeRequest req,
            Authentication auth){
        return ResponseEntity.status(HttpStatus.CREATED).body(service.addManual(req, auth.getName()));
    }

    @PatchMapping ("/api/charges/{id}")
    public ResponseEntity<ChargeResponse> update(@PathVariable("id") int chargeId,
            @Valid @RequestBody UpdateChargeRequest req){
        return ResponseEntity.ok(service.update(chargeId, req));
    }

    @GetMapping ("/api/charges")
    public ResponseEntity<List<ChargeResponse>> getByPeriod(
            @RequestParam("period") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate period){
        return ResponseEntity.ok(service.getByPeriod(period));
    }

    @GetMapping ("/api/charges/unpaid")
    public ResponseEntity<List<ChargeResponse>> getUnpaid(
            @RequestParam("period") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate period){
        return ResponseEntity.ok(service.getUnpaid(period));
    }

    @GetMapping ("/api/charges/overdue")
    public ResponseEntity<List<ChargeResponse>> getOverdue(){
        return ResponseEntity.ok(service.getOverdue(LocalDate.now()));
    }

    @GetMapping ("/api/households/{id}/charges")
    @PreAuthorize("hasRole('ADMIN') or @householdAccess.canViewHousehold(#householdId, authentication)")
    public ResponseEntity<List<ChargeResponse>> getByHousehold(@PathVariable("id") int householdId){
        return ResponseEntity.ok(service.getByHousehold(householdId));
    }
}
