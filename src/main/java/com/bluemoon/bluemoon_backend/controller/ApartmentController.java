package com.bluemoon.bluemoon_backend.controller;

import org.springframework.http.ResponseEntity;

import com.bluemoon.bluemoon_backend.dto.apartment.AddApartmentRequest;
import com.bluemoon.bluemoon_backend.dto.apartment.ApartmentResponse;
import com.bluemoon.bluemoon_backend.dto.apartment.UpdateApartmentRequest;
import com.bluemoon.bluemoon_backend.dto.household.HouseholdResponse;
import com.bluemoon.bluemoon_backend.service.ApartmentService;
import com.bluemoon.bluemoon_backend.service.HouseholdService;

import jakarta.validation.Valid;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController 
@RequestMapping ("/api/apartments")
public class ApartmentController {
    private final ApartmentService service;
    private final HouseholdService h_service;
    public ApartmentController(ApartmentService s, HouseholdService hs){
        this.service = s;
        this.h_service = hs;
    }

    @PostMapping
    public ResponseEntity<ApartmentResponse> add(@Valid @RequestBody AddApartmentRequest req){
        ApartmentResponse res = service.add(req);
        return ResponseEntity.status(HttpStatus.CREATED).body(res);
    }

    @GetMapping ("/{id}")
    public ResponseEntity<ApartmentResponse> getById(@PathVariable("id") int apartmentId){
        ApartmentResponse found = service.getById(apartmentId);
        return ResponseEntity.ok(found);
    }
    
    @GetMapping ("/code/{code}")
    public ResponseEntity<ApartmentResponse> getByCode(@PathVariable("code") String apartmentCode){
        ApartmentResponse found = service.getByCode(apartmentCode);
        return ResponseEntity.ok(found);
    }   

    @GetMapping ()
    public ResponseEntity<List<ApartmentResponse>> getAll(@RequestParam (required = false) String status){
        List<ApartmentResponse> found = service.getAll(status);
        return ResponseEntity.ok(found);
    }

    @PatchMapping ("/{id}")
    public ResponseEntity<ApartmentResponse> updateApartment(@PathVariable("id") int apartmentId, @Valid @RequestBody UpdateApartmentRequest req){
        ApartmentResponse edited = service.updateApartment(apartmentId, req);
        return ResponseEntity.ok(edited);
    }

    @GetMapping ("/count")
    public ResponseEntity<Long> countByStatus(@RequestParam String status){
        long count = service.countByStatus(status);
        return ResponseEntity.ok(count);
    }

    @GetMapping ("/{id}/households")
    public ResponseEntity<List<HouseholdResponse>> getHistoryByApartment(@PathVariable ("id") int apartmentId){
        List<HouseholdResponse> res = h_service.getHistoryByApartment(apartmentId);
        return ResponseEntity.ok(res);
    }

    @GetMapping("/{id}/households/current")
    public ResponseEntity<HouseholdResponse> getCurrentHousehold(@PathVariable("id") int apartmentId){
        HouseholdResponse res = h_service.getCurrentByApartment(apartmentId);
        return ResponseEntity.ok(res);
    }
}
