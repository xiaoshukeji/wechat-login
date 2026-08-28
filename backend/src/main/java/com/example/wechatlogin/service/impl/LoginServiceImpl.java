package com.example.wechatlogin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.wechatlogin.common.BusinessException;
import com.example.wechatlogin.config.IntegrationProperties;
import com.example.wechatlogin.config.LoginProperties;
import com.example.wechatlogin.config.SessionStore;
import com.example.wechatlogin.dto.LoginCreateRequest;
import com.example.wechatlogin.dto.LoginCreateResponse;
import com.example.wechatlogin.dto.LoginStatusResponse;
import com.example.wechatlogin.dto.LoginVerifyRequest;
import com.example.wechatlogin.dto.LoginVerifyResponse;
import com.example.wechatlogin.entity.LoginSession;
import com.example.wechatlogin.enums.LoginStatus;
import com.example.wechatlogin.mapper.LoginSessionMapper;
import com.example.wechatlogin.security.JwtTokenProvider;
import com.example.wechatlogin.service.LoginService;
import com.example.wechatlogin.wechat.WechatEvent;
import com.example.wechatlogin.wechat.WechatProperties;
import com.example.wechatlogin.wechat.WechatService;
import java.security.SecureRandom;
import java.net.URI;
import java.time.LocalDateTime;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LoginServiceImpl implements LoginService {
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private final LoginSessionMapper loginSessionMapper;
    private final SessionStore sessionStore;
    private final WechatService wechatService;
    private final WechatProperties wechatProperties;
    private final LoginProperties loginProperties;
    private final IntegrationProperties integrationProperties;
    private final JwtTokenProvider jwtTokenProvider;

    public LoginServiceImpl(LoginSessionMapper loginSessionMapper, SessionStore sessionStore,
            WechatService wechatService, WechatProperties wechatProperties,
            LoginProperties loginProperties, IntegrationProperties integrationProperties,
            JwtTokenProvider jwtTokenProvider) {
        this.loginSessionMapper = loginSessionMapper; this.sessionStore = sessionStore;
        this.wechatService = wechatService; this.wechatProperties = wechatProperties;
        this.loginProperties = loginProperties; this.integrationProperties = integrationProperties;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Override @Transactional
    public LoginCreateResponse createLogin(LoginCreateRequest request) {
        String clientId = resolveClientId(request);
        String redirectUri = resolveRedirectUri(request);
        String state = request == null ? null : blankToNull(request.state());
        String sessionId = UUID.randomUUID().toString().replace("-", "");
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expireTime = now.plusSeconds(wechatProperties.getQrExpireSeconds());

        LoginSession session = new LoginSession();
        session.setSessionId(sessionId); session.setSceneId(sessionId);
        session.setClientId(clientId); session.setRedirectUri(redirectUri);
        session.setState(state); session.setStatus(LoginStatus.WAIT_SCAN);
        session.setExpireTime(expireTime); session.setCreateTime(now);
        loginSessionMapper.insert(session);

        sessionStore.put(sessionId, new SessionStore.SessionData(
                LoginStatus.WAIT_SCAN.getValue(), sessionId, clientId, redirectUri, state, expireTime));

        String qrCodeUrl = wechatService.createQrCode(sessionId, wechatProperties.getQrExpireSeconds());
        return new LoginCreateResponse(sessionId, qrCodeUrl, clientId, redirectUri, state);
    }

    @Override
    public LoginStatusResponse getStatus(String sessionId) {
        LoginSession session = findBySessionId(sessionId);
        if (isExpired(session)) { expireSession(session); return statusResponse(session, LoginStatus.EXPIRED, null); }
        if (session.getStatus() == LoginStatus.LOGIN_SUCCESS && session.getOpenid() != null) {
            String token = jwtTokenProvider.createToken(session.getOpenid(), sessionId, session.getClientId());
            return statusResponse(session, LoginStatus.LOGIN_SUCCESS, token);
        }
        return statusResponse(session, session.getStatus(), null);
    }

    @Override @Transactional
    public LoginVerifyResponse verify(LoginVerifyRequest request) {
        LoginSession session = findBySessionId(request.sessionId());
        if (isExpired(session)) { expireSession(session); throw new BusinessException("验证码已过期，请刷新二维码后重试"); }
        if (session.getStatus() != LoginStatus.SCANNED) throw new BusinessException("请先使用微信扫码关注公众号");

        SessionStore.SessionData cached = sessionStore.get(request.sessionId());
        if (cached == null) { expireSession(session); throw new BusinessException("验证码已过期，请刷新二维码后重试"); }
        if (cached.attempts >= loginProperties.getMaxVerifyAttempts()) {
            expireSession(session); throw new BusinessException("验证码错误次数过多，请刷新二维码后重试");
        }
        if (!cached.code.equals(request.code())) {
            cached.attempts++;
            sessionStore.put(request.sessionId(), cached);
            if (cached.attempts >= loginProperties.getMaxVerifyAttempts()) {
                expireSession(session); throw new BusinessException("验证码错误次数过多，请刷新二维码后重试");
            }
            throw new BusinessException("验证码错误，还可尝试 " + (loginProperties.getMaxVerifyAttempts() - cached.attempts) + " 次");
        }

        int updated = loginSessionMapper.update(null, new LambdaUpdateWrapper<LoginSession>()
                .set(LoginSession::getStatus, LoginStatus.LOGIN_SUCCESS).set(LoginSession::getLoginCode, null)
                .eq(LoginSession::getSessionId, request.sessionId())
                .eq(LoginSession::getStatus, LoginStatus.SCANNED).eq(LoginSession::getLoginCode, request.code()));
        if (updated == 0) throw new BusinessException("当前二维码已被使用，请刷新后重试");

        sessionStore.remove(request.sessionId());
        String token = jwtTokenProvider.createToken(session.getOpenid(), request.sessionId(), session.getClientId());
        return new LoginVerifyResponse(true, token, session.getClientId(), session.getRedirectUri(), session.getState());
    }

    @Override @Transactional
    public void handleWechatEvent(WechatEvent event) {
        if (!"event".equalsIgnoreCase(event.msgType())) return;
        if ("unsubscribe".equalsIgnoreCase(event.event())) { expireOpenSessionsByOpenid(event.openid()); return; }
        if (!"subscribe".equalsIgnoreCase(event.event()) && !"SCAN".equalsIgnoreCase(event.event())) return;
        if (event.sceneId() == null || event.sceneId().isBlank()) return;
        bindScanAndSendCode(event.sceneId(), event.openid());
    }

    @Override @Transactional
    public void mockScan(String sessionId, String openid) {
        if (!wechatService.isMockMode()) throw new BusinessException(HttpStatus.FORBIDDEN, "真实微信模式下不能使用模拟扫码");
        bindScanAndSendCode(sessionId, openid == null || openid.isBlank() ? "mock-openid-" + sessionId.substring(0, 8) : openid);
    }

    @Scheduled(fixedRate = 30_000) @Transactional
    public void expireTimeoutSessions() {
        LocalDateTime now = LocalDateTime.now();
        for (LoginSession s : loginSessionMapper.selectList(new LambdaQueryWrapper<LoginSession>()
                .in(LoginSession::getStatus, LoginStatus.WAIT_SCAN, LoginStatus.SCANNED).lt(LoginSession::getExpireTime, now)))
            expireSession(s);
    }

    private void bindScanAndSendCode(String sessionId, String openid) {
        expireOtherActiveSession(openid, sessionId);
        LoginSession session = findBySessionId(sessionId);
        if (isExpired(session)) { expireSession(session); return; }
        if (session.getStatus() != LoginStatus.WAIT_SCAN) return;

        String code = String.format("%04d", SECURE_RANDOM.nextInt(10_000));
        LocalDateTime expireTime = LocalDateTime.now().plusSeconds(loginProperties.getCodeExpireSeconds());
        loginSessionMapper.update(null, new LambdaUpdateWrapper<LoginSession>()
                .set(LoginSession::getOpenid, openid).set(LoginSession::getLoginCode, code)
                .set(LoginSession::getStatus, LoginStatus.SCANNED).set(LoginSession::getExpireTime, expireTime)
                .eq(LoginSession::getSessionId, sessionId).eq(LoginSession::getStatus, LoginStatus.WAIT_SCAN));

        SessionStore.SessionData data = sessionStore.get(sessionId);
        if (data != null) { data.status = LoginStatus.SCANNED.getValue(); data.openid = openid;
            data.code = code; data.attempts = 0; data.expireTime = expireTime; sessionStore.put(sessionId, data); }
        wechatService.sendLoginCode(openid, code);
    }

    private LoginStatusResponse statusResponse(LoginSession s, LoginStatus st, String token) {
        return new LoginStatusResponse(st.getValue(), token, s.getClientId(), s.getRedirectUri(), s.getState());
    }

    private String resolveClientId(LoginCreateRequest r) {
        String cid = r == null ? null : blankToNull(r.clientId());
        if (cid == null) cid = integrationProperties.getDefaultClientId();
        if (!integrationProperties.getAllowedClientIds().contains(cid))
            throw new BusinessException(HttpStatus.FORBIDDEN, "clientId 未授权接入");
        return cid;
    }

    private String resolveRedirectUri(LoginCreateRequest r) {
        String uri = r == null ? null : blankToNull(r.redirectUri());
        if (uri == null) return null;
        try { URI u = URI.create(uri); if (u.getScheme() == null || u.getHost() == null) throw new IllegalArgumentException();
            if (!"http".equalsIgnoreCase(u.getScheme()) && !"https".equalsIgnoreCase(u.getScheme())) throw new IllegalArgumentException();
            if (!integrationProperties.getAllowedRedirectHosts().contains(u.getHost())) throw new IllegalArgumentException();
            return uri; } catch (RuntimeException e) { throw new BusinessException("redirectUri 不在允许的回跳域名白名单中"); }
    }

    private String blankToNull(String v) { return v == null || v.isBlank() ? null : v.trim(); }

    private void expireOtherActiveSession(String openid, String cur) {
        if (openid == null || openid.isBlank()) return;
        String active = sessionStore.getOpenidSession(openid);
        if (active == null || active.equals(cur)) return;
        LoginSession s = loginSessionMapper.selectOne(new LambdaQueryWrapper<LoginSession>()
                .eq(LoginSession::getSessionId, active).in(LoginSession::getStatus, LoginStatus.WAIT_SCAN, LoginStatus.SCANNED).last("LIMIT 1"));
        if (s != null) expireSession(s);
    }

    private LoginSession findBySessionId(String sid) {
        LoginSession s = loginSessionMapper.selectOne(new LambdaQueryWrapper<LoginSession>().eq(LoginSession::getSessionId, sid).last("LIMIT 1"));
        if (s == null) throw new BusinessException(HttpStatus.NOT_FOUND, "登录会话不存在");
        return s;
    }

    private boolean isExpired(LoginSession s) {
        return s.getStatus() != LoginStatus.LOGIN_SUCCESS && s.getExpireTime() != null && s.getExpireTime().isBefore(LocalDateTime.now());
    }

    private void expireSession(LoginSession s) {
        loginSessionMapper.update(null, new LambdaUpdateWrapper<LoginSession>().set(LoginSession::getStatus, LoginStatus.EXPIRED)
                .eq(LoginSession::getSessionId, s.getSessionId()).in(LoginSession::getStatus, LoginStatus.WAIT_SCAN, LoginStatus.SCANNED));
        sessionStore.remove(s.getSessionId());
    }

    private void expireOpenSessionsByOpenid(String openid) {
        if (openid == null || openid.isBlank()) return;
        for (LoginSession s : loginSessionMapper.selectList(new LambdaQueryWrapper<LoginSession>()
                .eq(LoginSession::getOpenid, openid).in(LoginSession::getStatus, LoginStatus.WAIT_SCAN, LoginStatus.SCANNED)))
            expireSession(s);
    }
}
