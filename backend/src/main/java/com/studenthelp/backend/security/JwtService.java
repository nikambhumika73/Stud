package com.studenthelp.backend.security;

import com.studenthelp.backend.common.DomainException;
import com.studenthelp.backend.config.AppProperties;
import com.studenthelp.backend.iam.UserRole;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class JwtService {

    private static final String HMAC_ALG = "HmacSHA256";
    private static final Base64.Encoder URL_ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder URL_DECODER = Base64.getUrlDecoder();

    private final AppProperties properties;
    private final ObjectMapper objectMapper;

    public JwtService(AppProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    public IssuedToken issueAccessToken(
            String userId,
            String institutionId,
            String name,
            String email,
            UserRole role,
            String companyId,
            String rollNo,
            long ttlSeconds
    ) {
        long now = Instant.now().getEpochSecond();
        long exp = now + Math.max(60, ttlSeconds);
        String jti = UUID.randomUUID().toString();

        Map<String, Object> claims = new LinkedHashMap<>();
        claims.put("sub", userId);
        claims.put("tenantId", institutionId);
        claims.put("name", name);
        claims.put("email", email);
        claims.put("role", role.getWireValue());
        if (companyId != null) {
            claims.put("companyId", companyId);
        }
        if (rollNo != null) {
            claims.put("rollNo", rollNo);
        }
        claims.put("jti", jti);
        claims.put("iat", now);
        claims.put("exp", exp);

        String token = sign(claims);
        return new IssuedToken(token, jti, now, exp);
    }

    public VerifiedClaims verify(String token) {
        if (token == null || token.isBlank()) {
            throw DomainException.unauthorized("Missing authentication token.");
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            throw DomainException.unauthorized("Invalid authentication token.");
        }
        String signedContent = parts[0] + "." + parts[1];
        byte[] expectedSig = hmacSha256(signedContent.getBytes(StandardCharsets.UTF_8));
        byte[] actualSig;
        try {
            actualSig = URL_DECODER.decode(parts[2]);
        } catch (IllegalArgumentException ex) {
            throw DomainException.unauthorized("Invalid authentication token.");
        }
        if (!MessageDigest.isEqual(expectedSig, actualSig)) {
            throw DomainException.unauthorized("Invalid authentication token signature.");
        }

        try {
            byte[] payloadBytes = URL_DECODER.decode(parts[1]);
            @SuppressWarnings("unchecked")
            Map<String, Object> claims = objectMapper.readValue(payloadBytes, Map.class);
            long exp = asLong(claims.get("exp"));
            long iat = asLong(claims.get("iat"));
            if (Instant.now().getEpochSecond() > exp) {
                throw DomainException.unauthorized("Session expired — please re-authenticate.");
            }
            String userId = asString(claims.get("sub"));
            String tenantId = asString(claims.get("tenantId"));
            String name = asString(claims.get("name"));
            String email = asString(claims.get("email"));
            UserRole role = UserRole.fromString(asString(claims.get("role")));
            String companyId = asString(claims.get("companyId"));
            String rollNo = asString(claims.get("rollNo"));
            String jti = asString(claims.get("jti"));
            if (userId == null || tenantId == null || email == null || role == null || jti == null) {
                throw DomainException.unauthorized("Invalid token claims.");
            }
            return new VerifiedClaims(userId, tenantId, name, email, role, companyId, rollNo, jti, iat, exp);
        } catch (DomainException ex) {
            throw ex;
        } catch (Exception ex) {
            throw DomainException.unauthorized("Malformed authentication token.");
        }
    }

    private String sign(Map<String, Object> claims) {
        try {
            String headerJson = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";
            String headerB64 = URL_ENCODER.encodeToString(headerJson.getBytes(StandardCharsets.UTF_8));
            String payloadJson = objectMapper.writeValueAsString(claims);
            String payloadB64 = URL_ENCODER.encodeToString(payloadJson.getBytes(StandardCharsets.UTF_8));
            String content = headerB64 + "." + payloadB64;
            String sigB64 = URL_ENCODER.encodeToString(hmacSha256(content.getBytes(StandardCharsets.UTF_8)));
            return content + "." + sigB64;
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to sign JWT", ex);
        }
    }

    private byte[] hmacSha256(byte[] input) {
        try {
            byte[] keyBytes = properties.getJwt().getSecret().getBytes(StandardCharsets.UTF_8);
            Mac mac = Mac.getInstance(HMAC_ALG);
            mac.init(new SecretKeySpec(keyBytes, HMAC_ALG));
            return mac.doFinal(input);
        } catch (Exception ex) {
            throw new IllegalStateException("HMAC failure", ex);
        }
    }

    private String asString(Object val) {
        return val == null ? null : String.valueOf(val);
    }

    private long asLong(Object val) {
        if (val instanceof Number num) {
            return num.longValue();
        }
        return Long.parseLong(String.valueOf(val));
    }

    public record IssuedToken(String token, String jti, long issuedAtEpochSec, long expiresAtEpochSec) {
    }

    public record VerifiedClaims(
            String userId,
            String institutionId,
            String name,
            String email,
            UserRole role,
            String companyId,
            String rollNo,
            String jti,
            long issuedAtEpochSec,
            long expiresAtEpochSec
    ) {
    }
}
