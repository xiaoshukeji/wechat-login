package com.example.wechatlogin.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * JWT 签名和有效期配置。
 */
@ConfigurationProperties(prefix = "app.jwt")
public class JwtProperties {
    private String secret = "change-this-jwt-secret-to-at-least-32-bytes";
    private long expirationSeconds = 86_400;

    public String getSecret() {
        return secret;
    }

    public void setSecret(String secret) {
        this.secret = secret;
    }

    public long getExpirationSeconds() {
        return expirationSeconds;
    }

    public void setExpirationSeconds(long expirationSeconds) {
        this.expirationSeconds = expirationSeconds;
    }
}
