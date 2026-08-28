package com.example.wechatlogin.config;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * In-memory session store — replaces Redis for lightweight deployment.
 * Sessions auto-expire after TTL via scheduled cleanup.
 */
@Component
public class SessionStore {
    private final Map<String, SessionData> store = new ConcurrentHashMap<>();

    public void put(String sessionId, SessionData data) {
        store.put(sessionId, data);
    }

    public SessionData get(String sessionId) {
        SessionData data = store.get(sessionId);
        if (data != null && data.expireTime.isBefore(LocalDateTime.now())) {
            store.remove(sessionId);
            return null;
        }
        return data;
    }

    public void remove(String sessionId) {
        store.remove(sessionId);
    }

    public String getOpenidSession(String openid) {
        for (Map.Entry<String, SessionData> e : store.entrySet()) {
            if (openid.equals(e.getValue().openid)
                    && e.getValue().expireTime.isAfter(LocalDateTime.now())) {
                return e.getKey();
            }
        }
        return null;
    }

    /** Clean up expired entries every 30 seconds. */
    @Scheduled(fixedRate = 30_000)
    public void cleanExpired() {
        LocalDateTime now = LocalDateTime.now();
        store.entrySet().removeIf(e -> e.getValue().expireTime.isBefore(now));
    }

    public int size() {
        return store.size();
    }

    /** Session state held in memory. */
    public static class SessionData {
        public String status;
        public String sceneId;
        public String openid;
        public String code;
        public int attempts;
        public String clientId;
        public String redirectUri;
        public String state;
        public LocalDateTime expireTime;

        public SessionData(String status, String sceneId, String clientId,
                           String redirectUri, String state, LocalDateTime expireTime) {
            this.status = status;
            this.sceneId = sceneId;
            this.clientId = clientId;
            this.redirectUri = redirectUri;
            this.state = state;
            this.expireTime = expireTime;
            this.attempts = 0;
        }
    }
}
