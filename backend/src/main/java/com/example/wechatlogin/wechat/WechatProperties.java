package com.example.wechatlogin.wechat;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 微信公众号接口配置。
 */
@ConfigurationProperties(prefix = "app.wechat")
public class WechatProperties {
    private String appId = "";
    private String appSecret = "";
    private String token = "";
    private boolean mockMode = true;
    private int qrExpireSeconds = 60;

    public String getAppId() {
        return appId;
    }

    public void setAppId(String appId) {
        this.appId = appId;
    }

    public String getAppSecret() {
        return appSecret;
    }

    public void setAppSecret(String appSecret) {
        this.appSecret = appSecret;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public boolean isMockMode() {
        return mockMode;
    }

    public void setMockMode(boolean mockMode) {
        this.mockMode = mockMode;
    }

    public int getQrExpireSeconds() {
        return qrExpireSeconds;
    }

    public void setQrExpireSeconds(int qrExpireSeconds) {
        this.qrExpireSeconds = qrExpireSeconds;
    }
}
