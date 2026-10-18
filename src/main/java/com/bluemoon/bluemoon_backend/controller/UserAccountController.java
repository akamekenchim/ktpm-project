package com.bluemoon.bluemoon_backend.controller;

import com.bluemoon.bluemoon_backend.dto.useraccount.ChangePasswordRequest;
import com.bluemoon.bluemoon_backend.dto.useraccount.RegisterRequest;
import com.bluemoon.bluemoon_backend.dto.useraccount.UpdateAccountRequest;
import com.bluemoon.bluemoon_backend.dto.useraccount.UserAccountResponse;
import com.bluemoon.bluemoon_backend.service.UserAccountService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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

    @GetMapping ("/{id}")
    public ResponseEntity<UserAccountResponse> getById(@PathVariable int id) {
        UserAccountResponse found = service.getById(id);
        return ResponseEntity.ok(found);
    }

    @PutMapping("/{id}/password")
    public ResponseEntity<Void> changePasswordById(@PathVariable int id, @Valid @RequestBody ChangePasswordRequest req){
        service.changePassword(id, req);
        return ResponseEntity.noContent().build();
    }
    @PatchMapping("/{id}")
    public ResponseEntity<UserAccountResponse> updateInformationById(@PathVariable int id, @Valid @RequestBody UpdateAccountRequest req){
        UserAccountResponse edited = service.updateAccount(id, req);
        return ResponseEntity.ok(edited);
    }
}