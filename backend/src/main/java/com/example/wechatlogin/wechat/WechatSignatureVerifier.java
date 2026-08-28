package com.example.wechatlogin.wechat;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import org.springframework.stereotype.Component;

/**
 * 微信公众号服务器签名校验器。
 */
@Component
public class WechatSignatureVerifier {
    private final WechatProperties properties;

    public WechatSignatureVerifier(WechatProperties properties) {
        this.properties = properties;
    }

    /**
     * 使用 token、timestamp、nonce 的 SHA-1 摘要校验微信签名。
     *
     * @param signature 微信签名
     * @param timestamp 时间戳
     * @param nonce 随机串
     * @return 是否通过
     */
    public boolean verify(String signature, String timestamp, String nonce) {
        if (properties.isMockMode()) {
            return true;
        }
        if (isBlank(signature) || isBlank(timestamp) || isBlank(nonce) || isBlank(properties.getToken())) {
            return false;
        }
        String[] values = {properties.getToken(), timestamp, nonce};
        Arrays.sort(values);
        return sha1(String.join("", values)).equalsIgnoreCase(signature);
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String sha1(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            byte[] bytes = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder();
            for (byte b : bytes) {
                builder.append(String.format("%02x", b));
            }
            return builder.toString();
        } catch (Exception exception) {
            throw new IllegalStateException("SHA-1 计算失败", exception);
        }
    }
}
