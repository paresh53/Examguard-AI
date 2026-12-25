package ai.examguard.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Service
public class JwtService {
    private final SecretKey key;
    private static final long TTL_SECONDS = 3600;
    public JwtService(@Value("${app.jwt.secret:}") String secret) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32)
            throw new IllegalStateException("JWT_SECRET must be configured with at least 32 characters");
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }
    public String issue(AppUser user) {
        Instant now=Instant.now();
        return Jwts.builder().subject(user.getEmail()).claim("user_id",user.getId().toString())
            .claim("tenant_id",user.getTenant().getId().toString()).claim("role",user.getRole())
            .claim("name",user.getFullName()).issuedAt(Date.from(now))
            .expiration(Date.from(now.plusSeconds(TTL_SECONDS))).signWith(key).compact();
    }
    public Claims parse(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }
    public long ttlSeconds(){return TTL_SECONDS;}
}