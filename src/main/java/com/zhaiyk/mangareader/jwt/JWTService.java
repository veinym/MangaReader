package com.zhaiyk.mangareader.jwt;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Service
public class JWTService {
    private static final int lifetime = 86400000; // 24 часа

    private final SecretKey key;

    public JWTService(@Value("${JWT_SECRET}") String secret) {
        byte[] secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (secret.isBlank() || secretBytes.length < 32) {
            throw new IllegalArgumentException("JWT_SECRET must contain at least 32 UTF-8 bytes");
        }
        this.key = Keys.hmacShaKeyFor(secretBytes);
    }

    public String generateToken(Authentication authentication) {
        UserDetails userDetails = (UserDetails) authentication.getPrincipal();
        return Jwts.builder()
                .subject(userDetails.getUsername()) // Современный метод (вместо setSubject)
                .issuedAt(new Date())               // (вместо setIssuedAt)
                .expiration(new Date(System.currentTimeMillis() + lifetime)) // (вместо setExpiration)
                .signWith(key) // Передаем только ключ. JJWT автоматически выберет безопасный HS256!
                .compact();
    }

    public String getNameFromJwt(String token) {
        return Jwts.parser()
                .verifyWith(key) // Современный метод (вместо setSigningKey)
                .build()
                .parseSignedClaims(token) // Современный метод (вместо parseClaimsJws)
                .getPayload() // Современный метод (вместо getBody)
                .getSubject();
    }

    public boolean isTokenValid(String token) {
        try {
            Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token);
            return true;
        } catch (Exception e) {
            // Чтобы не засорять консоль огромными портянками при истекших токенах (ExpiredJwtException),
            // в будущем здесь лучше ловить конкретные исключения и просто логировать info/warn.
            e.printStackTrace();
            return false;
        }
    }
}
