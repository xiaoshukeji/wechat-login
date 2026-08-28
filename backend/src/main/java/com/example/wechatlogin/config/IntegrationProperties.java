package com.example.wechatlogin.config;

import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Login integration settings for Shurong Innovation products.
 */
@ConfigurationProperties(prefix = "app.integration")
public class IntegrationProperties {
    private String defaultClientId = "shurong-web";
    private List<String> allowedClientIds = new ArrayList<>(List.of("shurong-web"));
    private List<String> allowedRedirectHosts = new ArrayList<>(List.of("localhost", "127.0.0.1"));

    public String getDefaultClientId() {
        return defaultClientId;
    }

    public void setDefaultClientId(String defaultClientId) {
        this.defaultClientId = defaultClientId;
    }

    public List<String> getAllowedClientIds() {
        return allowedClientIds;
    }

    public void setAllowedClientIds(List<String> allowedClientIds) {
        this.allowedClientIds = allowedClientIds;
    }

    public List<String> getAllowedRedirectHosts() {
        return allowedRedirectHosts;
    }

    public void setAllowedRedirectHosts(List<String> allowedRedirectHosts) {
        this.allowedRedirectHosts = allowedRedirectHosts;
    }
}
