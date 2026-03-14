package org.backend.javabackend.controller;

import org.backend.javabackend.annotation.CurrentUserId;
import org.backend.javabackend.dto.ChatRequest;
import org.backend.javabackend.service.MessageService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * 消息相关接口：在指定会话中发送消息（流式）、通用聊天（流式）
 */
@RestController
@RequestMapping("/api")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    @PostMapping(value = "/sessions/{id}/messages", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter postMessage(
            @CurrentUserId String userId,
            @PathVariable("id") String sessionId,
            @RequestBody ChatRequest req) {
        String content = req != null && req.getContent() != null ? req.getContent() : "";
        return messageService.streamChat(userId, sessionId, content);
    }

    @PostMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chat(
            @CurrentUserId String userId,
            @RequestBody ChatRequest req) {
        String content = req != null && req.getContent() != null ? req.getContent() : "";
        String sessionId = req != null ? req.getSessionId() : null;
        return messageService.streamChat(userId, sessionId, content);
    }
}
