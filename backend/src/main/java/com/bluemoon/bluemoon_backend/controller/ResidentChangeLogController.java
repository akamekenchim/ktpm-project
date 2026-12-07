package com.bluemoon.bluemoon_backend.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bluemoon.bluemoon_backend.dto.residentchangelog.AddChangeLogRequest;
import com.bluemoon.bluemoon_backend.dto.residentchangelog.ChangeLogResponse;
import com.bluemoon.bluemoon_backend.dto.residentchangelog.EndChangeLogRequest;
import com.bluemoon.bluemoon_backend.service.ResidentChangeLogService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/resident-changes")
public class ResidentChangeLogController {

    private final ResidentChangeLogService service;

    public ResidentChangeLogController(ResidentChangeLogService s){
        this.service = s;
    }

    @PostMapping
    public ResponseEntity<ChangeLogResponse> add(@Valid @RequestBody AddChangeLogRequest req){
        ChangeLogResponse res = service.add(req);
        return ResponseEntity.status(HttpStatus.CREATED).body(res);
    }

    @PostMapping("/{id}/end")
    public ResponseEntity<ChangeLogResponse> end(@PathVariable("id") int residentLogId,
                                                 @Valid @RequestBody EndChangeLogRequest req){
        return ResponseEntity.ok(service.end(residentLogId, req));
    }
}
