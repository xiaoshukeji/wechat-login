package com.example.wechatlogin;

import com.example.wechatlogin.config.CorsProperties;
import com.example.wechatlogin.config.IntegrationProperties;
import com.example.wechatlogin.config.LoginProperties;
import com.example.wechatlogin.security.JwtProperties;
import com.example.wechatlogin.wechat.WechatProperties;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
@MapperScan("com.example.wechatlogin.mapper")
@EnableConfigurationProperties({
        CorsProperties.class,
        IntegrationProperties.class,
        JwtProperties.class,
        LoginProperties.class,
        WechatProperties.class
})
public class WechatLoginApplication {
    public static void main(String[] args) {
        SpringApplication.run(WechatLoginApplication.class, args);
    }
}
