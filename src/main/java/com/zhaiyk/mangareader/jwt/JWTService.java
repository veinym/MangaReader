package com.zhaiyk.mangareader.jwt;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Service
public class JWTService {
    // Длина ключа должна быть не менее 256 бит (32 символа). У вас здесь 33 символа — отлично.
    private static final String SECRET_KEY = "SUPERDUPERPUPERKUPERKROKODILDO!?";
    private static final int lifetime = 86400000; // 24 часа

    // В JJWT 0.12+ рекомендуется использовать SecretKey вместо общего Key
    private final SecretKey key = Keys.hmacShaKeyFor(SECRET_KEY.getBytes(StandardCharsets.UTF_8));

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