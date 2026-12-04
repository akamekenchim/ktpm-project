package com.bluemoon.bluemoon_backend.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.bluemoon.bluemoon_backend.dto.vehicle.AddVehicleRequest;
import com.bluemoon.bluemoon_backend.dto.vehicle.UpdateVehicleRequest;
import com.bluemoon.bluemoon_backend.dto.vehicle.VehicleResponse;
import com.bluemoon.bluemoon_backend.service.VehicleService;

import jakarta.validation.Valid;

@RestController
public class VehicleController {
    private final VehicleService service;
    public VehicleController(VehicleService vs){
        this.service = vs;
    }

    @PostMapping ("/api/vehicles")
    public ResponseEntity<VehicleResponse> add(@Valid @RequestBody AddVehicleRequest req){
        return ResponseEntity.status(HttpStatus.CREATED).body(service.add(req));
    }

    @GetMapping ("/api/vehicles")
    public ResponseEntity<List<VehicleResponse>> search(
            @RequestParam (name = "status", required = false) String status,
            @RequestParam (name = "type", required = false) String type,
            @RequestParam (name = "plate", required = false) String plate){
        return ResponseEntity.ok(service.search(status, type, plate));
    }

    @GetMapping ("/api/vehicles/{id}")
    public ResponseEntity<VehicleResponse> getById(@PathVariable("id") int vehicleId){
        return ResponseEntity.ok(service.getById(vehicleId));
    }

    @GetMapping ("/api/vehicles/plate/{plate}")
    public ResponseEntity<VehicleResponse> getByPlate(@PathVariable("plate") String plate){
        return ResponseEntity.ok(service.getByPlate(plate));
    }

    @GetMapping ("/api/households/{id}/vehicles")
    public ResponseEntity<List<VehicleResponse>> getByHousehold(@PathVariable("id") int householdId,
            @RequestParam (name = "status", required = false) String status){
        return ResponseEntity.ok(service.getByHousehold(householdId, status));
    }

    @PatchMapping ("/api/vehicles/{id}")
    public ResponseEntity<VehicleResponse> update(@PathVariable("id") int vehicleId,
            @Valid @RequestBody UpdateVehicleRequest req){
        return ResponseEntity.ok(service.update(vehicleId, req));
    }

    @PostMapping ("/api/vehicles/{id}/cancel")
    public ResponseEntity<VehicleResponse> cancel(@PathVariable("id") int vehicleId){
        return ResponseEntity.ok(service.cancel(vehicleId));
    }
}
