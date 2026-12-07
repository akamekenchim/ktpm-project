package com.bluemoon.bluemoon_backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;

import com.bluemoon.bluemoon_backend.repository.UserAccountRepository;

/**
 * Phần đăng nhập cần DB, tách khỏi {@link SecurityConfig} để test controller không phải mock repository.
 */
@Configuration
public class AuthConfig {

    /** Tài khoản bị khóa (enabled = false) coi như không tồn tại -> cùng lỗi 401 với sai mật khẩu. */
    @Bean
    public UserDetailsService userDetailsService(UserAccountRepository userRepo) {
        return username -> userRepo.findByUsernameAndEnabledTrue(username)
                .map(u -> User.withUsername(u.getUsername())
                        .password(u.getPasswordHash())
                        .roles(u.getRole())
                        .build())
                .orElseThrow(() -> new UsernameNotFoundException("Không tìm thấy tài khoản"));
    }

    /**
     * Chạy với mọi request có token: tài khoản bị khóa/không còn tồn tại, hoặc vai trò trong DB đã khác
     * claim role -> token không còn hiệu lực (401), không phải chờ hết hạn 8 giờ.
     */
    @Bean
    public OAuth2TokenValidator<Jwt> accountTokenValidator(UserAccountRepository userRepo) {
        OAuth2Error error = new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN, "Account is no longer valid", null);
        return jwt -> userRepo.findByUsernameAndEnabledTrue(jwt.getSubject())
                .filter(u -> u.getRole().equals(jwt.getClaimAsString(SecurityConfig.ROLE_CLAIM)))
                .map(u -> OAuth2TokenValidatorResult.success())
                .orElseGet(() -> OAuth2TokenValidatorResult.failure(error));
    }

    @Bean
    public AuthenticationManager authenticationManager(UserDetailsService userDetailsService,
                                                       PasswordEncoder passwordEncoder) {
        // DaoAuthenticationProvider mặc định đổi UsernameNotFoundException thành BadCredentialsException
        // (không lộ username có tồn tại hay không)
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(provider);
    }
}
