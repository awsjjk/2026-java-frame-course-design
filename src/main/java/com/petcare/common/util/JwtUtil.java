package com.petcare.common.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

public final class JwtUtil {

    private static final String DEFAULT_SECRET = "petcare-ssm-jwt-secret-key-2026-frozen-baseline-32bytes";
    private static final long EXPIRATION_MILLIS = 24L * 60 * 60 * 1000;

    private static final SecretKey SIGNING_KEY = Keys.hmacShaKeyFor(
            System.getProperty("petcare.jwt.secret", DEFAULT_SECRET).getBytes(StandardCharsets.UTF_8)
    );

    private JwtUtil() {
    }

    public static String generateToken(Long userId, String username, String roleCode) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + EXPIRATION_MILLIS);
        return Jwts.builder()
                .setSubject(String.valueOf(userId))
                .claim("userId", userId)
                .claim("username", username)
                .claim("roleCode", roleCode)
                .setIssuedAt(now)
                .setExpiration(expiry)
                .signWith(SIGNING_KEY, SignatureAlgorithm.HS256)
                .compact();
    }

    public static Claims parseClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(SIGNING_KEY)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }
}
