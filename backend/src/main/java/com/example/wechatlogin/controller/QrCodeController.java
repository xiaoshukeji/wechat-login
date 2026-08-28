package com.example.wechatlogin.controller;

import com.example.wechatlogin.wechat.QrCodeGenerator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class QrCodeController {
    private final QrCodeGenerator generator;
    private final String baseUrl;

    public QrCodeController(QrCodeGenerator generator,
            @Value("${app.public-base-url}") String baseUrl) {
        this.generator = generator;
        this.baseUrl = baseUrl;
    }

    @GetMapping(value = "/api/qrcode/{sessionId}", produces = MediaType.IMAGE_PNG_VALUE)
    public byte[] getQrCode(@PathVariable String sessionId) {
        String url = baseUrl + "/s/" + sessionId;
        return generator.generatePng(url);
    }
}
