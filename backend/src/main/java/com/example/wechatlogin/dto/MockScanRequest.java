package com.example.wechatlogin.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 本地开发模拟扫码请求。
 *
 * @param sessionId 登录会话 ID
 * @param openid 模拟微信 openid
 */
public record MockScanRequest(
        @NotBlank(message = "sessionId 不能为空") String sessionId,
        String openid
) {
}
