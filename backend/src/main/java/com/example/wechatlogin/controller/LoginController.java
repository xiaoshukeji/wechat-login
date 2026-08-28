package com.example.wechatlogin.controller;

import com.example.wechatlogin.dto.LoginCreateRequest;
import com.example.wechatlogin.dto.LoginCreateResponse;
import com.example.wechatlogin.dto.LoginStatusResponse;
import com.example.wechatlogin.dto.LoginVerifyRequest;
import com.example.wechatlogin.dto.LoginVerifyResponse;
import com.example.wechatlogin.service.LoginService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 网站登录 REST 接口。
 */
@RestController
@RequestMapping("/api/login")
public class LoginController {
    private final LoginService loginService;

    public LoginController(LoginService loginService) {
        this.loginService = loginService;
    }

    /**
     * 创建登录二维码。
     *
     * @return 会话 ID 和二维码 URL
     */
    @PostMapping("/create")
    public LoginCreateResponse create(@Valid @RequestBody(required = false) LoginCreateRequest request) {
        return loginService.createLogin(request);
    }

    /**
     * 查询扫码和登录状态。
     *
     * @param sessionId 登录会话 ID
     * @return 当前登录状态
     */
    @GetMapping("/status/{sessionId}")
    public LoginStatusResponse status(@PathVariable String sessionId) {
        return loginService.getStatus(sessionId);
    }

    /**
     * 校验用户输入的四位验证码。
     *
     * @param request 验证请求
     * @return JWT 登录结果
     */
    @PostMapping("/verify")
    public LoginVerifyResponse verify(@Valid @RequestBody LoginVerifyRequest request) {
        return loginService.verify(request);
    }
}
