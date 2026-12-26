package com.blissapex.hrsp.security;

import com.blissapex.hrsp.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Service
@RequiredArgsConstructor
public class JwtService {

    private final JwtProperties jwtProperties;

    private SecretKey getSigningKey() {
        byte[] keyBytes;
        try {
            keyBytes = Decoders.BASE64.decode(jwtProperties.getSecret());
        } catch (IllegalArgumentException ex) {
            keyBytes = jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8);
        }
        return Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateToken(SecurityUser user) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + jwtProperties.getExpirationMs());
        return Jwts.builder()
                .subject(user.getUsername())
                .claim("userId", user.getUserId())
                .claim("role", user.getRole().name())
                .claim("employeeId", user.getEmployeeId())
                .claim("tokenVersion", user.getTokenVersion())
                .issuedAt(now)
                .expiration(expiry)
                .signWith(getSigningKey())
                .compact();
    }

    public String extractUsername(String token) {
        return parseClaims(token).getSubject();
    }

    public boolean isTokenValid(String token, UserDetails userDetails) {
        final Claims claims = parseClaims(token);
        final String username = claims.getSubject();
        if (username == null || !username.equalsIgnoreCase(userDetails.getUsername())) {
            return false;
        }
        if (claims.getExpiration().before(new Date()) || !userDetails.isEnabled()) {
            return false;
        }
        if (userDetails instanceof SecurityUser securityUser) {
            Number tokenVersionClaim = claims.get("tokenVersion", Number.class);
            if (tokenVersionClaim != null) {
                return tokenVersionClaim.intValue() == securityUser.getTokenVersion();
            }
            // Legacy pre-deployment tokens without claim remain valid only until user's version bumps
            return securityUser.getTokenVersion() == 0;
        }
        return true;
    }

    private Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
