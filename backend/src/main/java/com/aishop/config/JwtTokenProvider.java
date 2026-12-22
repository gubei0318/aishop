package com.aishop.config;

import com.aishop.common.CacheStore;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.*;

@Component
public class JwtTokenProvider {
    public static final String REALM_MEMBER = "member";
    public static final String REALM_ADMIN = "admin";

    private final SecretKey memberKey;
    private final SecretKey adminKey;
    private final long memberExpireSeconds;
    private final long adminExpireSeconds;
    private final CacheStore cacheStore;

    public JwtTokenProvider(
            @Value("${aishop.security.member-jwt-secret}") String memberSecret,
            @Value("${aishop.security.admin-jwt-secret}") String adminSecret,
            @Value("${aishop.security.member-jwt-expire-seconds:86400}") long memberExpireSeconds,
            @Value("${aishop.security.admin-jwt-expire-seconds:43200}") long adminExpireSeconds,
            CacheStore cacheStore) {
        if (memberSecret.equals(adminSecret)) {
            throw new IllegalArgumentException("MEMBER_JWT_SECRET and ADMIN_JWT_SECRET must be distinct");
        }
        this.memberKey = Keys.hmacShaKeyFor(ensureMinLength(memberSecret));
        this.adminKey = Keys.hmacShaKeyFor(ensureMinLength(adminSecret));
        this.memberExpireSeconds = memberExpireSeconds;
        this.adminExpireSeconds = adminExpireSeconds;
        this.cacheStore = cacheStore;
    }

    private byte[] ensureMinLength(String secret) {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalArgumentException("JWT secret must be at least 32 bytes");
        }
        return bytes;
    }

    public String createMemberToken(Long id, String username) {
        return createToken(memberKey, REALM_MEMBER, id, username, Set.of(), memberExpireSeconds);
    }

    public String createAdminToken(Long id, String username, Set<String> permissions) {
        return createToken(adminKey, REALM_ADMIN, id, username, permissions, adminExpireSeconds);
    }

    private String createToken(SecretKey key, String realm, Long id, String username, Set<String> perms, long ttlSec) {
        Instant now = Instant.now();
        String jti = UUID.randomUUID().toString();
        return Jwts.builder()
                .id(jti)
                .subject(String.valueOf(id))
                .claim("username", username)
                .claim("realm", realm)
                .claim("perms", new ArrayList<>(perms))
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(ttlSec)))
                .signWith(key)
                .compact();
    }

    public AuthenticatedUser parseMemberToken(String token) {
        return parseToken(memberKey, REALM_MEMBER, token);
    }

    public AuthenticatedUser parseAdminToken(String token) {
        return parseToken(adminKey, REALM_ADMIN, token);
    }

    @SuppressWarnings("unchecked")
    private AuthenticatedUser parseToken(SecretKey key, String expectedRealm, String token) {
        Claims claims = Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        String realm = claims.get("realm", String.class);
        if (!expectedRealm.equals(realm)) {
            throw new IllegalArgumentException("Realm mismatch");
        }
        String jti = claims.getId();
        if (jti != null && cacheStore.get("jwt:bl:" + jti) != null) {
            throw new IllegalArgumentException("Token revoked");
        }
        Long id = Long.valueOf(claims.getSubject());
        String username = claims.get("username", String.class);
        List<String> permList = claims.get("perms", List.class);
        Set<String> perms = permList == null ? Set.of() : new HashSet<>(permList);
        long expSec = claims.getExpiration().toInstant().getEpochSecond();
        return new AuthenticatedUser(id, username, realm, jti, expSec, perms);
    }

    public void revokeToken(AuthenticatedUser user) {
        long remain = user.expiresAtEpochSec() - Instant.now().getEpochSecond();
        if (remain > 0 && user.jti() != null) {
            cacheStore.set("jwt:bl:" + user.jti(), "1", Duration.ofSeconds(remain));
        }
    }

    public long getMemberExpireSeconds() { return memberExpireSeconds; }
    public long getAdminExpireSeconds() { return adminExpireSeconds; }
}
