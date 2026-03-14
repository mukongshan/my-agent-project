package org.backend.javabackend.service.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.backend.javabackend.config.AgentConfig;
import org.backend.javabackend.dto.AgentChatRequest;
import org.backend.javabackend.dto.AgentStreamEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * 调用 my-agent HTTP 的客户端（替代 DifyClient）
 */
@Service
public class MyAgentClient {

    private static final Logger log = LoggerFactory.getLogger(MyAgentClient.class);

    private final AgentConfig agentConfig;
    private final ObjectMapper objectMapper;
    private final ExecutorService executor = Executors.newCachedThreadPool();

    public MyAgentClient(AgentConfig agentConfig, ObjectMapper objectMapper) {
        this.agentConfig = agentConfig;
        this.objectMapper = objectMapper;
    }

    /**
     * 流式对话：POST /api/v1/chat，解析 SSE，回调 onEvent（content/done/error）
     */
    public void streamChat(
            String sessionId,
            String userMessage,
            List<AgentChatRequest.HistoryItem> history,
            boolean stream,
            Consumer<AgentStreamEvent> onEvent,
            Consumer<Exception> onError,
            Runnable onComplete) {

        executor.submit(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(agentConfig.getChatEndpoint());
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setRequestProperty("Accept", "text/event-stream");
                conn.setConnectTimeout((int) Math.min(agentConfig.getTimeout(), Integer.MAX_VALUE));
                conn.setReadTimeout((int) Math.min(agentConfig.getTimeout(), Integer.MAX_VALUE));
                conn.setDoOutput(true);

                AgentChatRequest body = AgentChatRequest.builder()
                        .sessionId(sessionId)
                        .userMessage(userMessage)
                        .history(history != null ? history : List.of())
                        .options(Map.of("stream", stream))
                        .build();
                String json = objectMapper.writeValueAsString(body);
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(json.getBytes(StandardCharsets.UTF_8));
                }

                int code = conn.getResponseCode();
                if (code != 200) {
                    String err = readErrorStream(conn);
                    log.error("Agent API error {}: {}", code, err);
                    onError.accept(new RuntimeException(friendlyMessage(code, err)));
                    return;
                }

                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        if (line.startsWith("data:")) {
                            String data = line.substring(5).trim();
                            if (data.isEmpty()) continue;
                            try {
                                AgentStreamEvent event = objectMapper.readValue(data, AgentStreamEvent.class);
                                onEvent.accept(event);
                                if (event.isDone() || event.isError()) break;
                            } catch (Exception e) {
                                log.warn("Parse SSE line failed: {}", data, e);
                            }
                        }
                    }
                }
                onComplete.run();
            } catch (Exception e) {
                log.error("MyAgentClient error", e);
                onError.accept(e);
            } finally {
                if (conn != null) conn.disconnect();
            }
        });
    }

    /**
     * 非流式：POST /api/v1/chat (stream: false)，返回完整 reply
     */
    public String chatSync(String sessionId, String userMessage, List<AgentChatRequest.HistoryItem> history) {
        // 可复用 streamChat 收齐 content 后返回，或单独实现 HTTP 调用取 JSON { "reply": "..." }
        throw new UnsupportedOperationException("非流式暂未实现，请使用 streamChat");
    }

    private static String readErrorStream(HttpURLConnection conn) {
        try (BufferedReader r = new BufferedReader(
                new InputStreamReader(conn.getErrorStream(), StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = r.readLine()) != null) sb.append(line);
            return sb.toString();
        } catch (Exception e) {
            return e.getMessage();
        }
    }

    private static String friendlyMessage(int code, String body) {
        return switch (code) {
            case 400 -> "请求参数错误，请重试";
            case 503 -> "推理服务暂时不可用，请稍后重试";
            case 429 -> "请求过于频繁，请稍后重试";
            default -> "服务暂时不可用（" + code + "），请稍后重试";
        };
    }
}
