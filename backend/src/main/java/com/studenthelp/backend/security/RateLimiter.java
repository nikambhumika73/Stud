package com.studenthelp.backend.security;

public interface RateLimiter {
    boolean allow(String key, int maxRequests, int windowSeconds);
}
