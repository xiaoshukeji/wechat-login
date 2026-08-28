package com.example.wechatlogin.controller;

import com.example.wechatlogin.config.SessionStore;
import com.example.wechatlogin.entity.LoginSession;
import com.example.wechatlogin.enums.LoginStatus;
import com.example.wechatlogin.mapper.LoginSessionMapper;
import com.example.wechatlogin.service.LoginService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import java.nio.charset.StandardCharsets;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ScanController {
    private final LoginSessionMapper sessionMapper;
    private final SessionStore sessionStore;
    private final LoginService loginService;

    public ScanController(LoginSessionMapper sessionMapper, SessionStore sessionStore,
            LoginService loginService) {
        this.sessionMapper = sessionMapper;
        this.sessionStore = sessionStore;
        this.loginService = loginService;
    }

    @GetMapping(value = "/s/{sessionId}", produces = MediaType.TEXT_HTML_VALUE)
    public byte[] scan(@PathVariable String sessionId) {
        LoginSession session = sessionMapper.selectOne(
                new LambdaQueryWrapper<LoginSession>()
                        .eq(LoginSession::getSessionId, sessionId).last("LIMIT 1"));
        if (session == null) return err("会话不存在或已过期");
        if (session.getStatus() == LoginStatus.EXPIRED) return err("会话已过期");
        if (session.getStatus() == LoginStatus.LOGIN_SUCCESS) return err("会话已使用");

        // Trigger scan if not yet scanned
        String code = "----";
        if (session.getStatus() == LoginStatus.WAIT_SCAN) {
            try {
                loginService.mockScan(sessionId, null);
            } catch (Exception ignored) {}
        }

        // Get the generated code from session store
        SessionStore.SessionData data = sessionStore.get(sessionId);
        if (data != null && data.code != null) {
            code = data.code;
        }

        StringBuilder sb = new StringBuilder();
        sb.append("<!DOCTYPE html><html lang=\"zh-CN\"><head><meta charset=\"UTF-8\">");
        sb.append("<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">");
        sb.append("<title>扫码成功 - 树融创新</title><style>");
        sb.append("*{margin:0;padding:0;box-sizing:border-box}");
        sb.append("body{font-family:-apple-system,sans-serif;background:linear-gradient(135deg,#f0fdf4,#dcfce7);");
        sb.append("display:flex;align-items:center;justify-content:center;min-height:100vh;padding:20px}");
        sb.append(".card{background:#fff;border-radius:20px;box-shadow:0 8px 32px rgba(0,0,0,.1);");
        sb.append("max-width:380px;width:100%;padding:40px 28px;text-align:center}");
        sb.append(".icon{font-size:60px;margin-bottom:16px}");
        sb.append("h2{font-size:22px;color:#16a34a;margin-bottom:6px}");
        sb.append(".sub{font-size:14px;color:#6b7280;margin-bottom:24px}");
        sb.append(".code-box{background:#f0fdf4;border:2px dashed #16a34a;border-radius:16px;");
        sb.append("padding:20px;margin:16px 0}");
        sb.append(".code-label{font-size:12px;color:#6b7280;margin-bottom:8px;text-transform:uppercase;letter-spacing:2px}");
        sb.append(".code{font-size:48px;font-weight:900;letter-spacing:16px;color:#1a2332;font-family:monospace}");
        sb.append(".timer{font-size:13px;color:#f59e0b;margin-top:12px}");
        sb.append(".footer{font-size:12px;color:#9ca3af;margin-top:20px;line-height:1.6}");
        sb.append("</style></head><body><div class=\"card\">");
        sb.append("<div class=\"icon\">✅</div>");
        sb.append("<h2>扫码成功</h2>");
        sb.append("<div class=\"sub\">请在登录页面输入验证码</div>");
        sb.append("<div class=\"code-box\">");
        sb.append("<div class=\"code-label\">验证码</div>");
        sb.append("<div class=\"code\">").append(code).append("</div>");
        sb.append("</div>");
        sb.append("<div class=\"timer\">⏱ 60秒内有效</div>");
        sb.append("<div class=\"footer\">关注「树融创新」公众号获取更多服务</div>");
        sb.append("</div></body></html>");
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private byte[] err(String msg) {
        String html = "<!DOCTYPE html><html><head><meta charset=\"UTF-8\"><meta name=\"viewport\" content=\"width=device-width,initial-scale=1\"></head>"
                + "<body style=\"text-align:center;padding:40px;font-family:sans-serif\">"
                + "<h2 style=\"color:#dc2626\">&#9888; " + msg + "</h2>"
                + "<p style=\"color:#6b7280\">请返回登录页面刷新二维码</p></body></html>";
        return html.getBytes(StandardCharsets.UTF_8);
    }
}
