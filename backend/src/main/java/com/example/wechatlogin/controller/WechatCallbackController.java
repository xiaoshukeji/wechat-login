package com.example.wechatlogin.controller;

import com.example.wechatlogin.service.LoginService;
import com.example.wechatlogin.wechat.WechatEvent;
import com.example.wechatlogin.wechat.WechatService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 微信公众号服务器配置和事件消息回调接口。
 */
@RestController
@RequestMapping("/wechat/callback")
public class WechatCallbackController {
    private final WechatService wechatService;
    private final LoginService loginService;

    public WechatCallbackController(WechatService wechatService, LoginService loginService) {
        this.wechatService = wechatService;
        this.loginService = loginService;
    }

    /**
     * 微信服务器 URL 验证入口。
     *
     * @param signature 微信签名
     * @param timestamp 时间戳
     * @param nonce 随机串
     * @param echostr 微信回显字符串
     * @return 验证成功返回 echostr
     */
    @GetMapping
    public ResponseEntity<String> validate(
            @RequestParam String signature,
            @RequestParam String timestamp,
            @RequestParam String nonce,
            @RequestParam String echostr
    ) {
        if (wechatService.verifySignature(signature, timestamp, nonce)) {
            return ResponseEntity.ok(echostr);
        }
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body("invalid signature");
    }

    /**
     * 接收微信 subscribe、SCAN、unsubscribe 事件。
     *
     * @param signature 微信签名
     * @param timestamp 时间戳
     * @param nonce 随机串
     * @param xml XML 消息体
     * @return 微信要求的 success 文本
     */
    @PostMapping
    public ResponseEntity<String> callback(
            @RequestParam String signature,
            @RequestParam String timestamp,
            @RequestParam String nonce,
            @RequestBody String xml
    ) {
        if (!wechatService.verifySignature(signature, timestamp, nonce)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("invalid signature");
        }
        WechatEvent event = wechatService.parseEvent(xml);
        loginService.handleWechatEvent(event);
        return ResponseEntity.ok("success");
    }
}
