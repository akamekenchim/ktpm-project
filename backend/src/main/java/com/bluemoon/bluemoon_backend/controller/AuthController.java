package com.bluemoon.bluemoon_backend.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.bluemoon.bluemoon_backend.dto.auth.LoginRequest;
import com.bluemoon.bluemoon_backend.dto.auth.LoginResponse;
import com.bluemoon.bluemoon_backend.dto.useraccount.UserAccountResponse;
import com.bluemoon.bluemoon_backend.service.AuthService;
import com.bluemoon.bluemoon_backend.service.UserAccountService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final UserAccountService userAccountService;

    public AuthController(AuthService authService, UserAccountService userAccountService) {
        this.authService = authService;
        this.userAccountService = userAccountService;
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest req) {
        return ResponseEntity.ok(authService.login(req));
    }

    /** Người đang đăng nhập: auth.getName() = claim "sub" của token. */
    @GetMapping("/me")
    public ResponseEntity<UserAccountResponse> me(Authentication auth) {
        return ResponseEntity.ok(userAccountService.getByUsername(auth.getName()));
    }
}
