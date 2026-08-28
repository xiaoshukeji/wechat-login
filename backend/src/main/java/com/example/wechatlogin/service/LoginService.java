package com.example.wechatlogin.service;

import com.example.wechatlogin.dto.LoginCreateResponse;
import com.example.wechatlogin.dto.LoginCreateRequest;
import com.example.wechatlogin.dto.LoginStatusResponse;
import com.example.wechatlogin.dto.LoginVerifyRequest;
import com.example.wechatlogin.dto.LoginVerifyResponse;
import com.example.wechatlogin.wechat.WechatEvent;

/**
 * 登录会话业务服务。
 */
public interface LoginService {

    /**
     * 创建新的登录二维码会话。
     *
     * @return 会话 ID 和二维码 URL
     */
    LoginCreateResponse createLogin(LoginCreateRequest request);

    /**
     * 查询登录会话状态。
     *
     * @param sessionId 登录会话 ID
     * @return 当前状态
     */
    LoginStatusResponse getStatus(String sessionId);

    /**
     * 校验用户在网页输入的公众号验证码。
     *
     * @param request 验证请求
     * @return JWT 登录结果
     */
    LoginVerifyResponse verify(LoginVerifyRequest request);

    /**
     * 处理微信关注或扫码事件。
     *
     * @param event 微信回调事件
     */
    void handleWechatEvent(WechatEvent event);

    /**
     * 本地开发模拟扫码。
     *
     * @param sessionId 登录会话 ID
     * @param openid 模拟 openid
     */
    void mockScan(String sessionId, String openid);
}
