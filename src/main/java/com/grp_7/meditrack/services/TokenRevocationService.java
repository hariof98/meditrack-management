package com.grp_7.meditrack.services;

import com.grp_7.meditrack.exceptions.InvalidTokenException;
import io.jsonwebtoken.JwtException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class TokenRevocationService {

    private final JwtService jwtService;
    private final Map<String, Instant> revokedTokens = new ConcurrentHashMap<>();

    public TokenRevocationService(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    public void revokeToken(String token) {
        removeExpiredRevocations();

        try {
            Instant expiration = jwtService.extractExpiration(token).toInstant();
            revokedTokens.put(token, expiration);
        } catch (JwtException | IllegalArgumentException exception) {
            throw new InvalidTokenException("Token is invalid or expired");
        }
    }

    public boolean isTokenRevoked(String token) {
        removeExpiredRevocations();
        return revokedTokens.containsKey(token);
    }

    private void removeExpiredRevocations() {
        Instant now = Instant.now();
        revokedTokens.entrySet().removeIf(entry -> !entry.getValue().isAfter(now));
    }
}
