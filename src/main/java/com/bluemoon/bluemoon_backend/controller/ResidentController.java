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

import com.bluemoon.bluemoon_backend.dto.resident.AddResidentRequest;
import com.bluemoon.bluemoon_backend.dto.resident.ResidentResponse;
import com.bluemoon.bluemoon_backend.dto.resident.UpdateResidentRequest;
import com.bluemoon.bluemoon_backend.dto.residentchangelog.ChangeLogResponse;
import com.bluemoon.bluemoon_backend.service.ResidentChangeLogService;
import com.bluemoon.bluemoon_backend.service.ResidentService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/residents")
public class ResidentController {

    private final ResidentService service;
    private final ResidentChangeLogService changeLogService;

    public ResidentController(ResidentService rs, ResidentChangeLogService cls){
        this.service = rs;
        this.changeLogService = cls;
    }

    @PostMapping
    public ResponseEntity<ResidentResponse> add(@Valid @RequestBody AddResidentRequest req){
        ResidentResponse res = service.add(req);
        return ResponseEntity.status(HttpStatus.CREATED).body(res);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ResidentResponse> getById(@PathVariable("id") int residentId){
        return ResponseEntity.ok(service.getById(residentId));
    }

    @GetMapping("/id-number/{idNumber}")
    public ResponseEntity<ResidentResponse> getByIdNumber(@PathVariable("idNumber") String idNumber){
        return ResponseEntity.ok(service.getByIdNumber(idNumber));
    }

    @GetMapping
    public ResponseEntity<List<ResidentResponse>> search(
            @RequestParam(name = "name", required = false) String name,
            @RequestParam(name = "status", required = false) String status){
        return ResponseEntity.ok(service.search(name, status));
    }

    @PatchMapping("/{id}")
    public ResponseEntity<ResidentResponse> update(@PathVariable("id") int residentId,
                                                   @Valid @RequestBody UpdateResidentRequest req){
        return ResponseEntity.ok(service.update(residentId, req));
    }

    /** Lịch sử biến đổi của một nhân khẩu; đặt ở controller của tài nguyên cha như /apartments/{id}/households. */
    @GetMapping("/{id}/changes")
    public ResponseEntity<List<ChangeLogResponse>> getChanges(
            @PathVariable("id") int residentId,
            @RequestParam(name = "type", required = false) String type){
        return ResponseEntity.ok(changeLogService.getHistory(residentId, type));
    }
}
