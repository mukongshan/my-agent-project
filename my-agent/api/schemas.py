# -*- coding: utf-8 -*-
"""Chat API 请求/响应模型"""

from typing import Optional
from pydantic import BaseModel, Field


class ChatMessage(BaseModel):
    role: str  # "user" | "assistant"
    content: str


class ChatOptions(BaseModel):
    stream: bool = True


class ChatRequest(BaseModel):
    session_id: str = Field(..., description="会话 ID，与 Java 端一致")
    user_message: str = Field(..., description="用户本轮输入")
    history: list[ChatMessage] = Field(default_factory=list, description="历史消息列表")
    options: ChatOptions = Field(default_factory=ChatOptions)


class ChatResponse(BaseModel):
    reply: str = Field(..., description="非流式时的完整回复")
