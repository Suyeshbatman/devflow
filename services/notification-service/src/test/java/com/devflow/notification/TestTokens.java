package com.devflow.notification;

import com.devflow.notification.config.JwtProperties;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.UUID;

// [CLASS] "final" = can't be extended. It creates REAL signed JWTs for tests, just like
//   user-service's TokenService does, using the same secret and issuer the marketplace expects.
final class TestTokens {
    private final JwtEncoder encoder;
    private final String issuer;

    // [CONSTRUCTOR] [PARAMETER] properties: the marketplace's own JWT settings (from application.yaml).
    TestTokens(JwtProperties properties){
        // [LOCAL VARIABLE]s: Base64 text → key bytes → an HMAC-SHA256 key OBJECT.
        byte[] keyBytes = Base64.getDecoder().decode(properties.secret());
        SecretKey key = new SecretKeySpec(keyBytes, "HmacSHA256");
        // [CONSTRUCTOR CALL] An encoder that can SIGN with that key.
        this.encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        this.issuer = properties.issuer();
    }

    // [METHOD] A valid token for this user and role, expiring in 1 hour.
    String forUser(UUID userId, String role) {
        return sign(userId, role, Instant.now().plus(Duration.ofHours(1)));
    }

    // [METHOD] A token that expired an hour ago (correctly signed, but too old).
    String expiredFor(UUID userId, String role) {
        return sign(userId, role, Instant.now().minus(Duration.ofHours(1)));
    }

    // [METHOD] private: builds the claims, then signs them.
    private String sign(UUID userId, String role, Instant expiresAt) {
        // [LOCAL VARIABLE] Builder pattern: the same claims user-service puts in real tokens.
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .issuedAt(expiresAt.minus(Duration.ofHours(1)))
                .expiresAt(expiresAt)
                .subject(userId.toString())
                .claim("roles", List.of(role))
                .build();
        // [LOCAL VARIABLE] The header must say HS256 (a shared-secret signature).
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        // [METHOD CALL] Sign it → a Jwt OBJECT → .getTokenValue() gives the "xxx.yyy.zzz" text.
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}


