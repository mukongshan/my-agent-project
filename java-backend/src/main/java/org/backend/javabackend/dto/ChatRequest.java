package org.backend.javabackend.dto;

import lombok.Data;

@Data
public class ChatRequest {
    private String content;       // 用户输入（与设计说明 POST /api/sessions/{id}/messages body 一致）
    private String sessionId; // 可选，不传则新建会话
}
