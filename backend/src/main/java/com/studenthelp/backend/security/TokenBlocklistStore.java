package com.studenthelp.backend.security;

public interface TokenBlocklistStore {
    void revokeToken(String tokenId, long expiresAtEpochSec);

    void revokeAllForUserBefore(String userId, long epochSec);

    boolean isRevoked(String tokenId, String userId, long issuedAtEpochSec);
}
