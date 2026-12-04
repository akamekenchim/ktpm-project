package com.bluemoon.bluemoon_backend.controller;

import com.bluemoon.bluemoon_backend.dto.useraccount.ChangePasswordRequest;
import com.bluemoon.bluemoon_backend.dto.useraccount.RegisterRequest;
import com.bluemoon.bluemoon_backend.dto.useraccount.UpdateAccountRequest;
import com.bluemoon.bluemoon_backend.dto.useraccount.UserAccountResponse;
import com.bluemoon.bluemoon_backend.service.UserAccountService;
import jakarta.validation.Valid;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserAccountController {

    private final UserAccountService service;

    public UserAccountController(UserAccountService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<UserAccountResponse> register(@Valid @RequestBody RegisterRequest req) {
        UserAccountResponse saved = service.register(req);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @GetMapping
    public ResponseEntity<List<UserAccountResponse>> getAll() {
        return ResponseEntity.ok(service.getAll());
    }

    @GetMapping ("/{id}")
    public ResponseEntity<UserAccountResponse> getById(@PathVariable int id) {
        UserAccountResponse found = service.getById(id);
        return ResponseEntity.ok(found);
    }

    @PostMapping("/{id}/disable")
    public ResponseEntity<UserAccountResponse> disable(@PathVariable int id) {
        return ResponseEntity.ok(service.setEnabled(id, false));
    }

    @PostMapping("/{id}/enable")
    public ResponseEntity<UserAccountResponse> enable(@PathVariable int id) {
        return ResponseEntity.ok(service.setEnabled(id, true));
    }

    @PutMapping("/me/password")
    public ResponseEntity<Void> changeMyPassword(@Valid @RequestBody ChangePasswordRequest req, Authentication auth){
        service.changePassword(auth.getName(), req);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/me")
    public ResponseEntity<UserAccountResponse> updateMyInformation(@Valid @RequestBody UpdateAccountRequest req, Authentication auth){
        UserAccountResponse edited = service.updateAccount(auth.getName(), req);
        return ResponseEntity.ok(edited);
    }
}