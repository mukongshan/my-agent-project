package org.backend.javabackend.controller;

import org.backend.javabackend.annotation.CurrentUserId;
import org.backend.javabackend.dto.*;
import org.backend.javabackend.service.SessionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 会话相关接口：会话列表、创建、详情（含消息列表）、删除
 */
@RestController
@RequestMapping("/api/sessions")
public class SessionController {

    private final SessionService sessionService;

    public SessionController(SessionService sessionService) {
        this.sessionService = sessionService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<SessionSummaryResponse>>> listSessions(@CurrentUserId String userId) {
        List<SessionSummaryResponse> list = sessionService.listSessionSummaries(userId);
        return ResponseEntity.ok(ApiResponse.success(list));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<SessionSummaryResponse>> createSession(
            @CurrentUserId String userId,
            @RequestBody(required = false) CreateSessionRequest req) {
        SessionSummaryResponse body = sessionService.createSession(userId, req);
        return ResponseEntity.ok(ApiResponse.success(body));
    }

    @GetMapping("/{id}/messages")
    public ResponseEntity<ApiResponse<SessionDetailResponse>> getSessionMessages(
            @CurrentUserId String userId,
            @PathVariable("id") String sessionId) {
        SessionDetailResponse body = sessionService.getSessionDetail(userId, sessionId);
        return ResponseEntity.ok(ApiResponse.success(body));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteSession(
            @CurrentUserId String userId,
            @PathVariable("id") String sessionId) {
        sessionService.deleteSession(userId, sessionId);
        return ResponseEntity.ok(ApiResponse.success(null));
    }
}
