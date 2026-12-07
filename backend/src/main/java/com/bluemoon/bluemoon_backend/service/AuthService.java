package com.bluemoon.bluemoon_backend.service;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;

import com.bluemoon.bluemoon_backend.dto.auth.LoginRequest;
import com.bluemoon.bluemoon_backend.dto.auth.LoginResponse;
import com.bluemoon.bluemoon_backend.dto.useraccount.UserAccountResponse;

@Service
public class AuthService {

    /** Một thông báo chung cho sai mật khẩu / bị khóa / không tồn tại. */
    public static final String LOGIN_FAILED = "Tên đăng nhập hoặc mật khẩu không đúng";

    private final AuthenticationManager authenticationManager;
    private final JwtTokenService tokenService;
    private final UserAccountService userAccountService;

    public AuthService(AuthenticationManager authenticationManager, JwtTokenService tokenService,
                       UserAccountService userAccountService) {
        this.authenticationManager = authenticationManager;
        this.tokenService = tokenService;
        this.userAccountService = userAccountService;
    }

    public LoginResponse login(LoginRequest req) {
        try {
            authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(req.username(), req.password()));
        } catch (AuthenticationServiceException e) {
            // Lỗi hệ thống (ví dụ mất kết nối DB), không phải sai mật khẩu -> 500
            throw e;
        } catch (AuthenticationException e) {
            // Gom mọi lỗi (sai mật khẩu, bị khóa, không tồn tại) về cùng một exception/thông báo
            throw new BadCredentialsException(LOGIN_FAILED);
        }
        UserAccountResponse user = userAccountService.getByUsername(req.username());
        JwtTokenService.IssuedToken t = tokenService.issue(user.username(), user.role());
        return new LoginResponse(t.token(), t.expiresAt(), user);
    }
}
