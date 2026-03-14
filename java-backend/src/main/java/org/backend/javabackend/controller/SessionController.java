package org.backend.javabackend.controller;

import org.backend.javabackend.annotation.CurrentUserId;
import org.backend.javabackend.dto.*;
import org.backend.javabackend.entity.Message;
import org.backend.javabackend.entity.Session;
import org.backend.javabackend.service.ChatOrchestrationService;
import org.backend.javabackend.service.MessageService;
import org.backend.javabackend.service.SessionService;
import org.backend.javabackend.service.UserService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 会话与消息 API（与《设计说明》一致：/api/sessions）
 */
@RestController
@RequestMapping("/api")
public class SessionController {

    private final UserService userService;
    private final SessionService sessionService;
    private final MessageService messageService;
    private final ChatOrchestrationService chatOrchestrationService;

    public SessionController(UserService userService,
                             SessionService sessionService,
                             MessageService messageService,
                             ChatOrchestrationService chatOrchestrationService) {
        this.userService = userService;
        this.sessionService = sessionService;
        this.messageService = messageService;
        this.chatOrchestrationService = chatOrchestrationService;
    }

    @GetMapping("/sessions")
    public ResponseEntity<ApiResponse<List<SessionSummaryResponse>>> listSessions(@CurrentUserId String userId) {
        var user = userService.getByUserId(userId);
        List<Session> list = sessionService.listByUser(user);
        List<SessionSummaryResponse> res = list.stream()
                .map(s -> SessionSummaryResponse.builder()
                        .id(s.getSessionId())
                        .title(s.getTitle())
                        .messageCount(0) // 可扩展：查消息数
                        .updatedAt(s.getUpdatedAt())
                        .build())
                .collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.success(res));
    }

    @PostMapping("/sessions")
    public ResponseEntity<ApiResponse<SessionSummaryResponse>> createSession(
            @CurrentUserId String userId,
            @RequestBody(required = false) CreateSessionRequest req) {
        var user = userService.getByUserId(userId);
        String title = req != null && req.getTitle() != null ? req.getTitle() : "新对话";
        Session s = sessionService.create(user, title);
        SessionSummaryResponse body = SessionSummaryResponse.builder()
                .id(s.getSessionId())
                .title(s.getTitle())
                .messageCount(0)
                .updatedAt(s.getUpdatedAt())
                .build();
        return ResponseEntity.ok(ApiResponse.success(body));
    }

    @GetMapping("/sessions/{id}/messages")
    public ResponseEntity<ApiResponse<SessionDetailResponse>> getSessionMessages(
            @CurrentUserId String userId,
            @PathVariable("id") String sessionId) {
        var user = userService.getByUserId(userId);
        Session s = sessionService.getBySessionIdAndUser(sessionId, user);
        List<Message> messages = messageService.listBySession(s);
        List<MessageResponse> msgRes = messages.stream()
                .map(m -> MessageResponse.builder()
                        .role(m.getRole().name())
                        .content(m.getContent())
                        .timestamp(m.getTimestamp())
                        .build())
                .collect(Collectors.toList());
        SessionDetailResponse body = SessionDetailResponse.builder()
                .id(s.getSessionId())
                .messages(msgRes)
                .build();
        return ResponseEntity.ok(ApiResponse.success(body));
    }

    @PostMapping(value = "/sessions/{id}/messages", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter postMessage(
            @CurrentUserId String userId,
            @PathVariable("id") String sessionId,
            @RequestBody ChatRequest req) {
        String content = req != null && req.getContent() != null ? req.getContent() : "";
        return chatOrchestrationService.chat(userId, sessionId, content);
    }

    @PostMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chat(
            @CurrentUserId String userId,
            @RequestBody ChatRequest req) {
        String content = req != null && req.getContent() != null ? req.getContent() : "";
        String sessionId = req != null ? req.getSessionId() : null;
        return chatOrchestrationService.chat(userId, sessionId, content);
    }

    @DeleteMapping("/sessions/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteSession(
            @CurrentUserId String userId,
            @PathVariable("id") String sessionId) {
        var user = userService.getByUserId(userId);
        sessionService.delete(sessionId, user);
        return ResponseEntity.ok(ApiResponse.success(null));
    }
}
