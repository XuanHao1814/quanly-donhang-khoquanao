package com.quanly.api.security;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    public record AccessToken(String value, long expiresInSeconds) {
    }

    private final JwtEncoder jwtEncoder;
    private final long accessMinutes;
    private final String issuer;

    public JwtService(JwtEncoder jwtEncoder,
                      @Value("${app.security.jwt.expiration-minutes}") long accessMinutes,
                      @Value("${app.security.jwt.issuer}") String issuer) {
        this.jwtEncoder = jwtEncoder;
        this.accessMinutes = accessMinutes;
        this.issuer = issuer;
    }

    /**
     * Token chi chua: ma nguoi dung (subject), ma phien (sid), thoi diem phat hanh va han dung.
     * Khong chua vai tro va khong chua thong tin nhay cam.
     */
    public AccessToken createAccessToken(Long userId, Long sessionId) {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(accessMinutes, ChronoUnit.MINUTES);

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(now)
                .expiresAt(expiresAt)
                .subject(String.valueOf(userId))
                .claim("sid", String.valueOf(sessionId))
                .build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new AccessToken(token, accessMinutes * 60);
    }
}