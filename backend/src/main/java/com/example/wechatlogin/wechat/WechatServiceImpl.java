package com.example.wechatlogin.wechat;

import com.example.wechatlogin.common.BusinessException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class WechatServiceImpl implements WechatService {
    private static final Logger log = LoggerFactory.getLogger(WechatServiceImpl.class);
    private final WechatProperties properties;
    private final WechatXmlParser xmlParser;
    private final WechatSignatureVerifier signatureVerifier;
    private final RestTemplate restTemplate;
    private final String publicBaseUrl;
    private volatile String cachedAccessToken;
    private volatile long accessTokenExpiresAt;

    public WechatServiceImpl(WechatProperties properties, WechatXmlParser xmlParser,
            WechatSignatureVerifier signatureVerifier,
            @Value("${app.public-base-url}") String publicBaseUrl) {
        this.properties = properties;
        this.xmlParser = xmlParser;
        this.signatureVerifier = signatureVerifier;
        this.restTemplate = new RestTemplate();
        this.publicBaseUrl = trimTrailingSlash(publicBaseUrl);
    }

    @Override
    public String getAccessToken() {
        ensureRealWechatConfigured();
        if (cachedAccessToken != null && System.currentTimeMillis() < accessTokenExpiresAt)
            return cachedAccessToken;
        String url = "https://api.weixin.qq.com/cgi-bin/token?grant_type=client_credential"
                + "&appid=" + properties.getAppId() + "&secret=" + properties.getAppSecret();
        Map<?, ?> response = restTemplate.getForObject(url, Map.class);
        if (response == null || response.get("access_token") == null)
            throw new BusinessException("获取微信 access_token 失败：" + errorMessage(response));
        cachedAccessToken = String.valueOf(response.get("access_token"));
        Object exp = response.get("expires_in");
        long secs = Long.parseLong(String.valueOf(exp == null ? 7200 : exp));
        accessTokenExpiresAt = System.currentTimeMillis() + Math.max(60, secs - 300) * 1000L;
        return cachedAccessToken;
    }

    @Override
    public String createQrCode(String sceneId, int expireSeconds) {
        // Always generate locally — no WeChat QR API needed
        return publicBaseUrl + "/api/qrcode/" + sceneId;
    }

    @Override
    public void sendLoginCode(String openid, String code) {
        if (properties.isMockMode()) {
            log.info("[MOCK] send code {} to {}", code, openid);
            return;
        }
        String accessToken = getAccessToken();
        String url = "https://api.weixin.qq.com/cgi-bin/message/custom/send?access_token=" + accessToken;
        Map<String, Object> text = new HashMap<>();
        text.put("content", "您的登录验证码：" + code + "，60秒内有效。");
        Map<String, Object> msgBody = new HashMap<>();
        msgBody.put("touser", openid);
        msgBody.put("msgtype", "text");
        msgBody.put("text", text);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(msgBody, headers);
        try {
            restTemplate.postForEntity(url, entity, Map.class);
        } catch (Exception e) {
            log.error("sendLoginCode failed: {}", e.getMessage());
        }
    }

    @Override
    public boolean verifySignature(String signature, String timestamp, String nonce) {
        if (properties.isMockMode()) return true;
        return signatureVerifier.verify(signature, timestamp, nonce);
    }

    @Override
    public WechatEvent parseEvent(String xml) {
        return xmlParser.parse(xml);
    }

    @Override
    public boolean isMockMode() {
        return properties.isMockMode();
    }

    private void ensureRealWechatConfigured() {
        if (properties.getAppId() == null || properties.getAppId().isBlank()
                || properties.getAppSecret() == null || properties.getAppSecret().isBlank())
            throw new BusinessException("微信公众号 AppId/AppSecret 未配置");
    }

    private String errorMessage(Map<?, ?> response) {
        if (response == null) return "无响应";
        return "errcode=" + response.get("errcode") + ", errmsg=" + response.get("errmsg");
    }

    private String trimTrailingSlash(String url) {
        return url != null && url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
