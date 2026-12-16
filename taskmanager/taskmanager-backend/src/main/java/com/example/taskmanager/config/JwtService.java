package com.example.taskmanager.config;

import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import javax.crypto.SecretKey;
import java.util.Date;

@Service
public class JwtService {
    @Value("${app.jwt.secret}") private String secret;
    @Value("${app.jwt.expiration}") private long expirationMs;
    private SecretKey key;

    @PostConstruct
    public void init() {
        byte[] decoded = Decoders.BASE64.decode(secret);
        if (decoded.length < 32 || expirationMs < 60_000 || expirationMs > 86_400_000)
            throw new IllegalArgumentException("Configure a strong JWT signing key and a lifetime of 1 minute to 24 hours.");
        key = Keys.hmacShaKeyFor(decoded);
    }

    public String generateToken(UserDetails user) {
        return Jwts.builder().subject(user.getUsername()).issuer("taskmanager")
                .issuedAt(new Date()).expiration(new Date(System.currentTimeMillis() + expirationMs))
                .signWith(key, Jwts.SIG.HS256).compact();
    }

    public String extractUsername(String token) {
        Claims claims = Jwts.parser().verifyWith(key).requireIssuer("taskmanager").build()
                .parseSignedClaims(token).getPayload();
        if (claims.getExpiration() == null || claims.getSubject() == null || claims.getSubject().isBlank())
            throw new JwtException("Invalid token claims");
        return claims.getSubject();
    }

    public boolean isTokenValid(String token, UserDetails details) {
        return details.getUsername().equals(extractUsername(token));
    }
}
