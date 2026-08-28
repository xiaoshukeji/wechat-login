package com.example.wechatlogin.dto;

/**
 * 登录状态响应。
 *
 * @param status 当前登录状态
 * @param token 登录成功后的 JWT
 * @param clientId 接入方应用 ID
 * @param redirectUri 登录成功后的接入方回跳地址
 * @param state 接入方透传状态
 */
public record LoginStatusResponse(String status, String token, String clientId, String redirectUri, String state) {
}
