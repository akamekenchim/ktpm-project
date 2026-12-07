package com.bluemoon.bluemoon_backend.service;

import java.time.Duration;
import java.time.Instant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import com.bluemoon.bluemoon_backend.config.SecurityConfig;

/** Phát token HS256: sub = username, role = ADMIN/RESIDENT, hạn app.jwt.ttl (mặc định 8 giờ). */
@Service
public class JwtTokenService {

    public record IssuedToken(String token, Instant expiresAt) {}

    private final JwtEncoder encoder;
    private final Duration ttl;

    public JwtTokenService(JwtEncoder encoder, @Value("${app.jwt.ttl:8h}") Duration ttl) {
        this.encoder = encoder;
        this.ttl = ttl;
    }

    public IssuedToken issue(String username, String role) {
        Instant now = Instant.now();
        Instant exp = now.plus(ttl);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("bluemoon-backend")
                .subject(username)
                .issuedAt(now)
                .expiresAt(exp)
                .claim(SecurityConfig.ROLE_CLAIM, role)
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new IssuedToken(token, exp);
    }
}
