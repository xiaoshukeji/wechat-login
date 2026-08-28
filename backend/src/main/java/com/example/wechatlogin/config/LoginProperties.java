package com.example.wechatlogin.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 登录验证码和防暴力破解配置。
 */
@ConfigurationProperties(prefix = "app.login")
public class LoginProperties {
    private int codeExpireSeconds = 60;
    private int maxVerifyAttempts = 5;

    public int getCodeExpireSeconds() {
        return codeExpireSeconds;
    }

    public void setCodeExpireSeconds(int codeExpireSeconds) {
        this.codeExpireSeconds = codeExpireSeconds;
    }

    public int getMaxVerifyAttempts() {
        return maxVerifyAttempts;
    }

    public void setMaxVerifyAttempts(int maxVerifyAttempts) {
        this.maxVerifyAttempts = maxVerifyAttempts;
    }
}
