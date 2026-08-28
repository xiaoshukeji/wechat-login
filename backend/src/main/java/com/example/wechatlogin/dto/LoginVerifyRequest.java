package com.example.wechatlogin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * 验证公众号验证码请求。
 *
 * @param sessionId 登录会话 ID
 * @param code 四位数字验证码
 */
public record LoginVerifyRequest(
        @NotBlank(message = "sessionId 不能为空")
        String sessionId,
        @Pattern(regexp = "^\\d{4}$", message = "验证码必须是4位数字")
        String code
) {
}
