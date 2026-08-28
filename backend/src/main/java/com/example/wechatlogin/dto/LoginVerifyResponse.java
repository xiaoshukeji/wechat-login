package com.example.wechatlogin.dto;

/**
 * 验证码登录响应。
 *
 * @param success 是否登录成功
 * @param token 登录成功后的 JWT
 * @param clientId 接入方应用 ID
 * @param redirectUri 登录成功后的接入方回跳地址
 * @param state 接入方透传状态
 */
public record LoginVerifyResponse(boolean success, String token, String clientId, String redirectUri, String state) {
}
