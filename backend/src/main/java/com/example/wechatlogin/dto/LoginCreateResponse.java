package com.example.wechatlogin.dto;

/**
 * 创建登录二维码响应。
 *
 * @param sessionId 登录会话 ID
 * @param qrCodeUrl 公众号二维码地址
 * @param clientId 接入方应用 ID
 * @param redirectUri 登录成功后的接入方回跳地址
 * @param state 接入方透传状态
 */
public record LoginCreateResponse(String sessionId, String qrCodeUrl, String clientId, String redirectUri, String state) {
}
