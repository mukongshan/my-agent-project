package org.backend.javabackend.dto;

import lombok.Data;

@Data
public class CreateSessionRequest {
    private String title; // 可选，新建会话标题
}
