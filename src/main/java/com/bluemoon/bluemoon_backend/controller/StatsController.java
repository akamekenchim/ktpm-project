package com.bluemoon.bluemoon_backend.controller;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.bluemoon.bluemoon_backend.dto.stats.CollectedResponse;
import com.bluemoon.bluemoon_backend.dto.stats.ContributionTableResponse;
import com.bluemoon.bluemoon_backend.dto.stats.FeeStatsResponse;
import com.bluemoon.bluemoon_backend.dto.stats.OverviewResponse;
import com.bluemoon.bluemoon_backend.dto.stats.PeriodStatsResponse;
import com.bluemoon.bluemoon_backend.service.StatsService;

@RestController
@RequestMapping("/api/stats")
public class StatsController {
    private final StatsService service;

    public StatsController(StatsService service){
        this.service = service;
    }

    @GetMapping("/overview")
    public ResponseEntity<OverviewResponse> overview(){
        return ResponseEntity.ok(service.overview());
    }

    @GetMapping("/period")
    public ResponseEntity<PeriodStatsResponse> period(
            @RequestParam("period") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate period){
        return ResponseEntity.ok(service.period(period));
    }

    @GetMapping("/fees/{id}")
    public ResponseEntity<FeeStatsResponse> fee(@PathVariable("id") int feeId,
            @RequestParam(value = "period", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate period){
        return ResponseEntity.ok(service.fee(feeId, period));
    }

    @GetMapping("/contributions")
    public ResponseEntity<ContributionTableResponse> contributions(
            @RequestParam("period") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate period){
        return ResponseEntity.ok(service.contributions(period));
    }

    @GetMapping("/collected")
    public ResponseEntity<CollectedResponse> collected(
            @RequestParam("from") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam("to") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to){
        return ResponseEntity.ok(service.collected(from, to));
    }
}
