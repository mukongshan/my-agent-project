package org.backend.javabackend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * my-agent 推理服务配置（与 Dify 解耦）
 */
@Configuration
@ConfigurationProperties(prefix = "app.agent")
public class AgentConfig {
    private String url = "http://localhost:8000";
    private long timeout = 120_000L;

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    public long getTimeout() {
        return timeout;
    }

    public void setTimeout(long timeout) {
        this.timeout = timeout;
    }

    public String getChatEndpoint() {
        return url + "/api/v1/chat";
    }
}
