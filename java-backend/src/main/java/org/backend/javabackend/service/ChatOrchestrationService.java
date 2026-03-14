package org.backend.javabackend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.backend.javabackend.config.AgentConfig;
import org.backend.javabackend.dto.AgentChatRequest;
import org.backend.javabackend.dto.AgentStreamEvent;
import org.backend.javabackend.entity.Session;
import org.backend.javabackend.entity.User;
import org.backend.javabackend.repository.SessionRepository;
import org.backend.javabackend.service.client.MyAgentClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 对话编排：会话/消息 + 调 my-agent，转发 SSE
 */
@Service
public class ChatOrchestrationService {

    private static final Logger log = LoggerFactory.getLogger(ChatOrchestrationService.class);
    private static final int HISTORY_LIMIT = 20;

    private final UserService userService;
    private final SessionService sessionService;
    private final MessageService messageService;
    private final SessionRepository sessionRepository;
    private final MyAgentClient myAgentClient;
    private final AgentConfig agentConfig;
    private final ObjectMapper objectMapper;

    public ChatOrchestrationService(UserService userService,
                                   SessionService sessionService,
                                   MessageService messageService,
                                   SessionRepository sessionRepository,
                                   MyAgentClient myAgentClient,
                                   AgentConfig agentConfig,
                                   ObjectMapper objectMapper) {
        this.userService = userService;
        this.sessionService = sessionService;
        this.messageService = messageService;
        this.sessionRepository = sessionRepository;
        this.myAgentClient = myAgentClient;
        this.agentConfig = agentConfig;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public SseEmitter chat(String userId, String sessionIdOrNull, String query) {
        User user = userService.getByUserId(userId);
        Session session;
        if (sessionIdOrNull != null && !sessionIdOrNull.isBlank()) {
            session = sessionService.getBySessionIdAndUser(sessionIdOrNull, user);
        } else {
            session = sessionService.create(user, titleFromQuery(query));
        }

        // 先取历史（不含本条），再落库用户消息，再调 agent
        List<AgentChatRequest.HistoryItem> history = messageService.getRecentHistory(session, HISTORY_LIMIT)
                .stream()
                .map(h -> new AgentChatRequest.HistoryItem(h.role(), h.content()))
                .toList();

        messageService.saveUserMessage(session, query);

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
                                saveAssistantAndUpdateSession(session, reply);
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

    @Transactional
    public void saveAssistantAndUpdateSession(Session session, String reply) {
        messageService.saveAssistantMessage(session, reply);
        sessionRepository.save(session);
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
