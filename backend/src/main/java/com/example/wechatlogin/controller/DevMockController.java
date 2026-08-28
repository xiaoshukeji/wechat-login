package com.example.wechatlogin.controller;

import com.example.wechatlogin.common.BusinessException;
import com.example.wechatlogin.dto.MockScanRequest;
import com.example.wechatlogin.service.LoginService;
import com.example.wechatlogin.wechat.WechatService;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 本地开发辅助接口，仅在微信模拟模式启用时可用。
 */
@RestController
@RequestMapping("/api/dev")
public class DevMockController {
    private final WechatService wechatService;
    private final LoginService loginService;

    public DevMockController(WechatService wechatService, LoginService loginService) {
        this.wechatService = wechatService;
        this.loginService = loginService;
    }

    /**
     * 生成本地模拟二维码图片。
     *
     * @param sessionId 登录会话 ID
     * @return SVG 图片
     */
    @GetMapping(value = "/mock-qrcode/{sessionId}", produces = "image/svg+xml")
    public byte[] mockQrCode(@PathVariable String sessionId) {
        ensureMockMode();
        String svg = """
                <svg xmlns="http://www.w3.org/2000/svg" width="320" height="320" viewBox="0 0 320 320">
                  <rect width="320" height="320" fill="#f8fafc"/>
                  <rect x="28" y="28" width="264" height="264" rx="18" fill="#ffffff" stroke="#d7dee8" stroke-width="2"/>
                  <rect x="56" y="56" width="64" height="64" fill="#111827"/>
                  <rect x="200" y="56" width="64" height="64" fill="#111827"/>
                  <rect x="56" y="200" width="64" height="64" fill="#111827"/>
                  <rect x="144" y="142" width="32" height="32" fill="#16a34a"/>
                  <rect x="188" y="142" width="22" height="22" fill="#111827"/>
                  <rect x="144" y="194" width="22" height="22" fill="#111827"/>
                  <rect x="218" y="204" width="28" height="28" fill="#16a34a"/>
                  <text x="160" y="292" text-anchor="middle" font-family="Arial, sans-serif" font-size="13" fill="#475569">Mock QR: %s</text>
                </svg>
                """.formatted(sessionId.substring(0, Math.min(10, sessionId.length())));
        return svg.getBytes(StandardCharsets.UTF_8);
    }

    /**
     * 本地模拟一次微信扫码关注事件。
     *
     * @param request 模拟扫码请求
     * @return 处理结果
     */
    @PostMapping(value = "/mock-scan", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Map<String, Object> mockScan(@Valid @RequestBody MockScanRequest request) {
        ensureMockMode();
        loginService.mockScan(request.sessionId(), request.openid());
        return Map.of("success", true);
    }

    private void ensureMockMode() {
        if (!wechatService.isMockMode()) {
            throw new BusinessException("当前未启用微信模拟模式");
        }
    }
}
