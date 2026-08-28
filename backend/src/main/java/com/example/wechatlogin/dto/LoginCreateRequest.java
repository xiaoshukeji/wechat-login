package com.example.wechatlogin.dto;

import jakarta.validation.constraints.Size;

/**
 * Login QR creation request from a Shurong Innovation client application.
 *
 * @param clientId calling application ID
 * @param redirectUri optional HTTPS callback URL after login
 * @param state optional opaque state returned to the caller
 */
public record LoginCreateRequest(
        @Size(max = 64, message = "clientId 长度不能超过64")
        String clientId,
        @Size(max = 512, message = "redirectUri 长度不能超过512")
        String redirectUri,
        @Size(max = 256, message = "state 长度不能超过256")
        String state
) {
}
