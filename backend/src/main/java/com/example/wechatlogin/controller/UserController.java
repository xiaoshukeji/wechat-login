package com.example.wechatlogin.controller;

import io.jsonwebtoken.Claims;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user")
public class UserController {

    @GetMapping("/me")
    public Map<String, Object> me(Authentication authentication) {
        Map<String, Object> data = new HashMap<>();
        data.put("openid", authentication.getName());
        data.put("loginTime", LocalDateTime.now().toString());
        if (authentication.getDetails() instanceof Claims claims) {
            data.put("sessionId", claims.get("sessionId"));
            data.put("clientId", claims.get("clientId"));
        }
        return data;
    }
}
