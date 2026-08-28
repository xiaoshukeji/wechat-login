package com.example.wechatlogin.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Component;

/**
 * JWT 生成和校验工具。
 */
@Component
public class JwtTokenProvider {
    private final JwtProperties jwtProperties;
    private final SecretKey secretKey;

    public JwtTokenProvider(JwtProperties jwtProperties) {
        this.jwtProperties = jwtProperties;
        this.secretKey = Keys.hmacShaKeyFor(jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 为已通过公众号验证码的用户生成 JWT。
     *
     * @param openid 微信 openid
     * @param sessionId 登录会话 ID
     * @param clientId 接入方应用 ID
     * @return JWT 字符串
     */
    public String createToken(String openid, String sessionId, String clientId) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(openid)
                .claim("sessionId", sessionId)
                .claim("clientId", clientId)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(jwtProperties.getExpirationSeconds())))
                .signWith(secretKey)
                .compact();
    }

    /**
     * 解析并校验 JWT。
     *
     * @param token JWT 字符串
     * @return JWT Claims
     */
    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
