package org.backend.javabackend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * 调用 my-agent POST /chat 的请求体（与《设计说明》一致）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentChatRequest {
    @JsonProperty("session_id")
    private String sessionId;
    @JsonProperty("user_message")
    private String userMessage;
    private List<HistoryItem> history;
    private Map<String, Object> options;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class HistoryItem {
        private String role;
        private String content;
    }
}
