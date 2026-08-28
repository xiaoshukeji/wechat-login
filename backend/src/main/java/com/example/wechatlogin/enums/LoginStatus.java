package com.example.wechatlogin.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonValue;

/**
 * 登录会话状态机。
 */
public enum LoginStatus {
    WAIT_SCAN("WAIT_SCAN"),
    SCANNED("SCANNED"),
    LOGIN_SUCCESS("LOGIN_SUCCESS"),
    EXPIRED("EXPIRED");

    @EnumValue
    private final String value;

    LoginStatus(String value) {
        this.value = value;
    }

    @JsonValue
    public String getValue() {
        return value;
    }
}
