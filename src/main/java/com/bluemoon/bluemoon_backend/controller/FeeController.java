package com.bluemoon.bluemoon_backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.bluemoon.bluemoon_backend.dto.fee.AddFeeRateRequest;
import com.bluemoon.bluemoon_backend.dto.fee.AddFeeRequest;
import com.bluemoon.bluemoon_backend.dto.fee.FeeRateResponse;
import com.bluemoon.bluemoon_backend.dto.fee.FeeResponse;
import com.bluemoon.bluemoon_backend.dto.fee.UpdateFeeRateRequest;
import com.bluemoon.bluemoon_backend.dto.fee.UpdateFeeRequest;
import com.bluemoon.bluemoon_backend.service.FeeRateService;
import com.bluemoon.bluemoon_backend.service.FeeService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/fees")
public class FeeController {
    private final FeeService feeService;
    private final FeeRateService feeRateService;

    public FeeController(FeeService feeService, FeeRateService feeRateService) {
        this.feeService = feeService;
        this.feeRateService = feeRateService;
    }

    @PostMapping
    public ResponseEntity<FeeResponse> add(@Valid @RequestBody AddFeeRequest req, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(feeService.add(req, auth.getName()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<FeeResponse> getById(@PathVariable int id) {
        return ResponseEntity.ok(feeService.getById(id));
    }

    @GetMapping
    public ResponseEntity<List<FeeResponse>> search(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String status) {
        return ResponseEntity.ok(feeService.search(name, category, status));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<FeeResponse> update(@PathVariable int id,
                                              @Valid @RequestBody UpdateFeeRequest req) {
        return ResponseEntity.ok(feeService.update(id, req));
    }

    @PostMapping("/{id}/close")
    public ResponseEntity<FeeResponse> close(@PathVariable int id) {
        return ResponseEntity.ok(feeService.close(id));
    }

    @PostMapping("/{id}/reopen")
    public ResponseEntity<FeeResponse> reopen(@PathVariable int id) {
        return ResponseEntity.ok(feeService.reopen(id));
    }

    @PostMapping("/{id}/rates")
    public ResponseEntity<FeeRateResponse> addRate(@PathVariable int id,
                                                   @Valid @RequestBody AddFeeRateRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(feeRateService.addRate(id, req));
    }

    @PatchMapping("/{feeId}/rates/{rateId}")
    public ResponseEntity<FeeRateResponse> updateRate(@PathVariable int feeId, @PathVariable int rateId,
                                                      @Valid @RequestBody UpdateFeeRateRequest req) {
        return ResponseEntity.ok(feeRateService.updateRate(feeId, rateId, req));
    }

    @GetMapping("/{id}/rates")
    public ResponseEntity<List<FeeRateResponse>> getRates(@PathVariable int id) {
        return ResponseEntity.ok(feeRateService.getRates(id));
    }
}
