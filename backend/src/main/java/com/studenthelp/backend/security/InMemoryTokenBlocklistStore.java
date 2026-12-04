package com.studenthelp.backend.security;

import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class InMemoryTokenBlocklistStore implements TokenBlocklistStore {

    private final Map<String, Long> revokedTokens = new ConcurrentHashMap<>();
    private final Map<String, Long> userRevokeBefore = new ConcurrentHashMap<>();

    @Override
    public void revokeToken(String tokenId, long expiresAtEpochSec) {
        if (tokenId != null && !tokenId.isBlank()) {
            revokedTokens.put(tokenId, expiresAtEpochSec);
            cleanupExpired();
        }
    }

    @Override
    public void revokeAllForUserBefore(String userId, long epochSec) {
        if (userId != null && !userId.isBlank()) {
            userRevokeBefore.merge(userId, epochSec, Math::max);
        }
    }

    @Override
    public boolean isRevoked(String tokenId, String userId, long issuedAtEpochSec) {
        if (tokenId != null) {
            Long exp = revokedTokens.get(tokenId);
            if (exp != null && exp >= Instant.now().getEpochSecond()) {
                return true;
            }
        }
        if (userId != null) {
            Long cutoff = userRevokeBefore.get(userId);
            return cutoff != null && issuedAtEpochSec <= cutoff;
        }
        return false;
    }

    private void cleanupExpired() {
        long now = Instant.now().getEpochSecond();
        revokedTokens.entrySet().removeIf(e -> e.getValue() < now);
    }
}
