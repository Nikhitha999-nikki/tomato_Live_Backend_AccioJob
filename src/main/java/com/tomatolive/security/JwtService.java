package com.tomatolive.security;

import com.tomatolive.domain.Actor;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

@Service
public class JwtService {
    private final SecretKey key;

    public JwtService(@Value("${jwt.secret}") String secret) {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) throw new IllegalStateException("JWT_SECRET must contain at least 32 bytes");
        key = Keys.hmacShaKeyFor(bytes);
    }

    public String createToken(Actor actor) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(actor.getId())
                .claim("role", actor.getRole().name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(24 * 60 * 60)))
                .signWith(key)
                .compact();
    }

    public Claims parse(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }
}
