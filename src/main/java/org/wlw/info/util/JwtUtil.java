package org.wlw.info.util;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.DecodedJWT;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Date;

@Component
public class JwtUtil {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expire}")
    private long expire;

    public String generate(String username, String role, Long institutionId) {
        return JWT.create()
                .withSubject(username)
                .withClaim("role", role)
                // 机构ID（监管员为 null，统一存 0 便于反序列化，读取时还原为 null）
                .withClaim("institutionId", institutionId == null ? 0L : institutionId)
                .withIssuedAt(new Date())
                .withExpiresAt(new Date(System.currentTimeMillis() + expire))
                .sign(Algorithm.HMAC256(secret));
    }

    public String getUsername(String token) {
        return parse(token).getSubject();
    }

    public String getRole(String token) {
        return parse(token).getClaim("role").asString();
    }

    public DecodedJWT parse(String token) {
        return JWT.require(Algorithm.HMAC256(secret)).build().verify(token);
    }
}
