package org.backend.javabackend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.backend.javabackend.config.AgentConfig;
import org.backend.javabackend.dto.AgentChatRequest;
import org.backend.javabackend.entity.Message;
import org.backend.javabackend.entity.Session;
import org.backend.javabackend.repository.MessageRepository;
import org.backend.javabackend.repository.SessionRepository;
import org.backend.javabackend.service.client.MyAgentClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

@Service
public class MessageService {

    private static final Logger log = LoggerFactory.getLogger(MessageService.class);
    private static final int HISTORY_LIMIT = 20;

    private final MessageRepository messageRepository;
    private final UserService userService;
    private final SessionService sessionService;
    private final SessionRepository sessionRepository;
    private final MyAgentClient myAgentClient;
    private final AgentConfig agentConfig;
    private final ObjectMapper objectMapper;

    public MessageService(MessageRepository messageRepository,
                          UserService userService,
                          SessionService sessionService,
                          SessionRepository sessionRepository,
                          MyAgentClient myAgentClient,
                          AgentConfig agentConfig,
                          ObjectMapper objectMapper) {
        this.messageRepository = messageRepository;
        this.userService = userService;
        this.sessionService = sessionService;
        this.sessionRepository = sessionRepository;
        this.myAgentClient = myAgentClient;
        this.agentConfig = agentConfig;
        this.objectMapper = objectMapper;
    }

    public List<Message> listBySession(Session session) {
        return messageRepository.findBySessionOrderByTimestampAsc(session);
    }

    /**
     * 最近 N 条消息，转为 my-agent 的 history 格式
     */
    public List<AgentChatHistoryItem> getRecentHistory(Session session, int maxCount) {
        List<Message> all = messageRepository.findBySessionOrderByTimestampAsc(session);
        int from = Math.max(0, all.size() - maxCount);
        return all.subList(from, all.size()).stream()
                .map(m -> new AgentChatHistoryItem(m.getRole().name(), m.getContent()))
                .collect(Collectors.toList());
    }

    @Transactional
    public Message saveUserMessage(Session session, String content) {
        Message m = Message.builder()
                .session(session)
                .role(Message.MessageRole.user)
                .content(content)
                .timestamp(LocalDateTime.now())
                .build();
        return messageRepository.save(m);
    }

    @Transactional
    public Message saveAssistantMessage(Session session, String content) {
        Message m = Message.builder()
                .session(session)
                .role(Message.MessageRole.assistant)
                .content(content)
                .timestamp(LocalDateTime.now())
                .build();
        return messageRepository.save(m);
    }

    @Transactional
    public void deleteBySession(Session session) {
        messageRepository.deleteBySession(session);
    }

    public record AgentChatHistoryItem(String role, String content) {}

    @Transactional
    public SseEmitter streamChat(String userId, String sessionIdOrNull, String query) {
        Session session;
        if (sessionIdOrNull != null && !sessionIdOrNull.isBlank()) {
            session = sessionService.getBySessionIdAndUser(sessionIdOrNull, userService.getByUserId(userId));
        } else {
            session = sessionService.create(userService.getByUserId(userId), titleFromQuery(query));
        }

        List<AgentChatRequest.HistoryItem> history = getRecentHistory(session, HISTORY_LIMIT)
                .stream()
                .map(h -> new AgentChatRequest.HistoryItem(h.role(), h.content()))
                .toList();

        saveUserMessage(session, query);

        SseEmitter emitter = new SseEmitter(agentConfig.getTimeout());
        AtomicReference<StringBuilder> fullReply = new AtomicReference<>(new StringBuilder());

        emitter.onTimeout(() -> {
            log.warn("SSE timeout session {}", session.getSessionId());
            emitter.complete();
        });
        emitter.onError(e -> log.warn("SSE error session {}", session.getSessionId(), e));

        myAgentClient.streamChat(
                session.getSessionId(),
                query,
                history,
                true,
                event -> {
                    try {
                        if (event.isContent()) {
                            fullReply.get().append(event.getContent());
                            sendSse(emitter, "message", "content", event.getContent(), session.getSessionId());
                        }
                        if (event.isDone()) {
                            String reply = fullReply.get().toString().trim();
                            if (!reply.isEmpty()) {
                                saveAssistantMessage(session, reply);
                                sessionRepository.save(session);
                            }
                            sendSse(emitter, "message_end", null, null, session.getSessionId());
                            emitter.complete();
                        }
                        if (event.isError()) {
                            sendSse(emitter, "message", "answer", "抱歉，服务暂时不可用：" + event.getError(), session.getSessionId());
                            sendSse(emitter, "message_end", null, null, session.getSessionId());
                            emitter.complete();
                        }
                    } catch (Exception e) {
                        log.error("Process agent event failed", e);
                    }
                },
                err -> {
                    try {
                        sendSse(emitter, "message", "answer", "抱歉，服务暂时不可用，请稍后重试", session.getSessionId());
                        sendSse(emitter, "message_end", null, null, session.getSessionId());
                    } catch (Exception e) {
                        log.error("Send error event failed", e);
                    }
                    emitter.complete();
                },
                () -> {}
        );

        return emitter;
    }

    private void sendSse(SseEmitter emitter, String event, String key, String value, String sessionId) {
        try {
            java.util.Map<String, Object> map = new java.util.HashMap<>();
            map.put("event", event);
            map.put("session_id", sessionId != null ? sessionId : "");
            if (key != null && value != null) {
                map.put(key, value);
            }
            String json = objectMapper.writeValueAsString(map);
            emitter.send(SseEmitter.event().name(event).data(json));
        } catch (IOException e) {
            log.error("Send SSE failed", e);
        }
    }

    private static String titleFromQuery(String query) {
        if (query == null || query.isBlank()) return "新对话";
        return query.length() > 20 ? query.substring(0, 20) + "..." : query;
    }
}
