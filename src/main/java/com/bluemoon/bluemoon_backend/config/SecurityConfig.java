package com.bluemoon.bluemoon_backend.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

import jakarta.servlet.http.HttpServletResponse;

/**
 * Cấu hình Spring Security: JWT không trạng thái (HS256), CORS dùng lại {@link CorsConfig}.
 *
 * Chỉ phụ thuộc vào property (không cần repository) để test controller import được bằng
 * {@code @Import(SecurityConfig.class)} mà không phải mock thêm bean nào.
 * Phần cần DB (UserDetailsService, AuthenticationManager) nằm ở {@link AuthConfig}.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

    /** Tên claim chứa vai trò (ADMIN / RESIDENT) trong token. */
    public static final String ROLE_CLAIM = "role";

    public static final String MSG_UNAUTHORIZED = "Bạn chưa đăng nhập hoặc phiên đăng nhập đã hết hạn";
    public static final String MSG_FORBIDDEN = "Bạn không có quyền thực hiện thao tác này";

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   JwtAuthenticationConverter jwtAuthenticationConverter) throws Exception {
        AuthenticationEntryPoint entryPoint = (req, res, ex) -> writeError(res, HttpStatus.UNAUTHORIZED, MSG_UNAUTHORIZED);
        AccessDeniedHandler deniedHandler = (req, res, ex) -> writeError(res, HttpStatus.FORBIDDEN, MSG_FORBIDDEN);

        // Bỏ qua token khi đăng nhập: client còn gửi kèm token cũ/hết hạn vẫn phải đăng nhập lại được
        RequestMatcher loginRequest = PathPatternRequestMatcher.withDefaults()
                .matcher(HttpMethod.POST, "/api/auth/login");
        BearerTokenResolver defaultResolver = new DefaultBearerTokenResolver();
        BearerTokenResolver tokenResolver = req -> loginRequest.matches(req) ? null : defaultResolver.resolve(req);

        http
            .csrf(AbstractHttpConfigurer::disable)
            // Không có bean CorsConfigurationSource -> Spring Security dùng cấu hình CORS của Spring MVC (CorsConfig)
            .cors(Customizer.withDefaults())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                // Preflight CORS không mang token
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                // Trang lỗi nội bộ của Spring Boot; nếu chặn thì lỗi thật bị che thành 401
                .requestMatchers("/error").permitAll()
                .requestMatchers(loginRequest).permitAll()
                .requestMatchers(HttpMethod.GET, "/api/auth/me").authenticated()
                .requestMatchers(HttpMethod.PUT, "/api/users/me/password").authenticated()
                .requestMatchers(HttpMethod.PATCH, "/api/users/me").authenticated()
                // RESIDENT chỉ được XEM charge/payment của hộ mình. Ở tầng URL chỉ cần đăng nhập;
                // kiểm tra "hộ của mình" nằm ở @PreAuthorize trên controller (bean householdAccess).
                .requestMatchers(HttpMethod.GET,
                        "/api/households/*/charges",
                        "/api/households/*/payments",
                        "/api/charges/*/payments",
                        "/api/payments/receipt/*").authenticated()
                // Lệch thiết kế có chủ đích: thiết kế ghi "còn lại authenticated()", nhưng như vậy RESIDENT
                // xem/sửa được mọi thứ. Mọi endpoint còn lại chỉ cho ADMIN.
                .anyRequest().hasRole("ADMIN"))
            .oauth2ResourceServer(o -> o
                .bearerTokenResolver(tokenResolver)
                .jwt(j -> j.jwtAuthenticationConverter(jwtAuthenticationConverter))
                .authenticationEntryPoint(entryPoint)
                .accessDeniedHandler(deniedHandler))
            .exceptionHandling(e -> e
                .authenticationEntryPoint(entryPoint)
                .accessDeniedHandler(deniedHandler));
        return http.build();
    }

    /** Claim "role" = ADMIN -> quyền ROLE_ADMIN (để dùng hasRole("ADMIN")). */
    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName(ROLE_CLAIM);
        authorities.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return converter;
    }

    /**
     * Khóa HS256 lấy từ app.jwt.secret (Base64, tối thiểu 32 byte).
     * Không cấu hình -> sinh khóa ngẫu nhiên, mọi token mất hiệu lực sau khi restart.
     */
    @Bean
    public SecretKey jwtSecretKey(@Value("${app.jwt.secret:}") String secret) {
        byte[] bytes;
        if (secret == null || secret.isBlank()) {
            bytes = new byte[32];
            new SecureRandom().nextBytes(bytes);
            log.warn("Chưa cấu hình app.jwt.secret: dùng khóa JWT ngẫu nhiên, token sẽ mất hiệu lực khi khởi động lại");
        } else {
            try {
                bytes = Base64.getDecoder().decode(secret.trim());
            } catch (IllegalArgumentException e) {
                throw new IllegalStateException("app.jwt.secret phải là chuỗi Base64", e);
            }
            if (bytes.length < 32) {
                throw new IllegalStateException("app.jwt.secret phải dài tối thiểu 32 byte (sau khi giải Base64)");
            }
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    public JwtEncoder jwtEncoder(SecretKey jwtSecretKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(jwtSecretKey));
    }

    /**
     * Validator mặc định kiểm tra exp/nbf (lệch đồng hồ cho phép 60 giây). Các validator khai báo thành bean
     * (kiểm tra tài khoản trong DB, xem {@link AuthConfig}) chạy thêm; test chỉ import SecurityConfig thì không có.
     */
    @Bean
    public JwtDecoder jwtDecoder(SecretKey jwtSecretKey, ObjectProvider<OAuth2TokenValidator<Jwt>> extraValidators) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(jwtSecretKey)
                .macAlgorithm(MacAlgorithm.HS256).build();
        List<OAuth2TokenValidator<Jwt>> validators = new ArrayList<>();
        validators.add(JwtValidators.createDefault());
        extraValidators.orderedStream().forEach(validators::add);
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(validators));
        return decoder;
    }

    /** Ghi JSON cùng dạng ErrorResponse: {status, message, fieldErrors: null, timestamp}. */
    private static void writeError(HttpServletResponse res, HttpStatus status, String message) throws IOException {
        res.setStatus(status.value());
        res.setCharacterEncoding(StandardCharsets.UTF_8.name());
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        String body = "{\"status\":" + status.value()
                + ",\"message\":\"" + message + "\""
                + ",\"fieldErrors\":null"
                + ",\"timestamp\":\"" + LocalDateTime.now() + "\"}";
        res.getWriter().write(body);
    }
}
