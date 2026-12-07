package com.bluemoon.bluemoon_backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.bluemoon.bluemoon_backend.dto.household.AddHouseholdRequest;
import com.bluemoon.bluemoon_backend.dto.household.HouseholdResponse;
import com.bluemoon.bluemoon_backend.dto.household.MoveOutRequest;
import com.bluemoon.bluemoon_backend.dto.household.UndoMoveOutRequest;
import com.bluemoon.bluemoon_backend.dto.household.UpdateHouseholdRequest;
import com.bluemoon.bluemoon_backend.dto.resident.ResidentResponse;
import com.bluemoon.bluemoon_backend.service.HouseholdService;
import com.bluemoon.bluemoon_backend.service.ResidentService;

import jakarta.validation.Valid;

@RestController 
@RequestMapping ("/api/households")
public class HouseholdController {
    private final HouseholdService service;
    private final ResidentService residentService;

    public HouseholdController(HouseholdService hs, ResidentService rs){
        this.service = hs;
        this.residentService = rs;
    }

    @PostMapping ()
    public ResponseEntity<HouseholdResponse> add(@Valid @RequestBody AddHouseholdRequest req){
        HouseholdResponse res = service.add(req);
        return ResponseEntity.status(HttpStatus.CREATED).body(res);
    }   

    @GetMapping ("/{id}")
    public ResponseEntity<HouseholdResponse> getById(@PathVariable("id") int householdId){
        HouseholdResponse res = service.getById(householdId);
        return ResponseEntity.ok(res);
    }

    @GetMapping ("/code/{code}")
    public ResponseEntity<HouseholdResponse> getByCode(@PathVariable("code") String householdCode){
        HouseholdResponse res = service.getByCode(householdCode);
        return ResponseEntity.ok(res);
    }

    @GetMapping ()
    public ResponseEntity<List<HouseholdResponse>> getAll(@RequestParam (name = "status", required = false) String status){
        List<HouseholdResponse> res = service.getAll(status);
        return ResponseEntity.ok(res);
    }

    @GetMapping ("/count")
    public ResponseEntity<Long> countByStatus(@RequestParam (required = true) String status){
        Long res = service.countByStatus(status);
        return ResponseEntity.ok(res);
    }

    @PatchMapping ("/{id}")
    public ResponseEntity<HouseholdResponse> update(@PathVariable ("id") int householdId, @Valid @RequestBody UpdateHouseholdRequest req){
        HouseholdResponse res = service.update(householdId, req);
        return ResponseEntity.ok(res);
    }

    @PostMapping("/{id}/move-out")
    public ResponseEntity<HouseholdResponse> moveOut(@PathVariable("id") int householdId,
                                                    @Valid @RequestBody MoveOutRequest req){
        HouseholdResponse res = service.moveOut(householdId, req);
        return ResponseEntity.ok(res);
    }

    @PostMapping("/{id}/undo-move-out")
    public ResponseEntity<HouseholdResponse> undoMoveOut(@PathVariable("id") int householdId,
                                                        @Valid @RequestBody UndoMoveOutRequest req){
        return ResponseEntity.ok(service.undoMoveOut(householdId, req));
    }

    /** Nhân khẩu của một hộ; đặt ở controller của tài nguyên cha như /apartments/{id}/households. */
    @GetMapping("/{id}/residents")
    public ResponseEntity<List<ResidentResponse>> getResidents(@PathVariable("id") int householdId){
        return ResponseEntity.ok(residentService.getByHousehold(householdId));
    }

}
