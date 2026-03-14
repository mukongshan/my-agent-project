# -*- coding: utf-8 -*-
"""Chat HTTP 接口：POST /chat，支持流式与非流式"""

import json
import os
import sys

CURRENT_DIR = os.path.dirname(os.path.abspath(__file__))
PROJECT_ROOT = os.path.dirname(CURRENT_DIR)
if PROJECT_ROOT not in sys.path:
    sys.path.insert(0, PROJECT_ROOT)

from fastapi import APIRouter, HTTPException
from fastapi.responses import StreamingResponse

from api.schemas import ChatRequest, ChatResponse
from agent.react_agent import ReactAgent
from utils.logger_handler import get_logger

logger = get_logger("default")

router = APIRouter(prefix="/api/v1", tags=["chat"])

# 单例 Agent，无状态
_agent: ReactAgent | None = None


def get_agent() -> ReactAgent:
    global _agent
    if _agent is None:
        _agent = ReactAgent()
    return _agent


@router.post("/chat")
def chat(req: ChatRequest):
    """与设计说明一致：history + user_message，stream 控制流式/非流式"""
    stream = req.options.stream
    logger.info(
        "[FastAPI] POST /api/v1/chat 请求 session_id=%s stream=%s history_len=%d",
        req.session_id,
        stream,
        len(req.history) if req.history else 0,
    )
    agent = get_agent()

    if stream:
        return stream_chat(agent, req)
    return sync_chat(agent, req)


def stream_chat(agent: ReactAgent, req: ChatRequest):
    """SSE 流式：每行 data: {"content": "片段"}，结束 data: {"done": true}"""

    def generate():
        try:
            for chunk in agent.execute_stream(
                user_message=req.user_message,
                history=[{"role": m.role, "content": m.content} for m in req.history],
            ):
                yield f"data: {json.dumps({'content': chunk}, ensure_ascii=False)}\n\n"
            yield f"data: {json.dumps({'done': True}, ensure_ascii=False)}\n\n"
        except Exception as e:
            yield f"data: {json.dumps({'error': str(e), 'done': True}, ensure_ascii=False)}\n\n"

    return StreamingResponse(
        generate(),
        media_type="text/event-stream",
        headers={"Cache-Control": "no-cache", "Connection": "keep-alive"},
    )


def sync_chat(agent: ReactAgent, req: ChatRequest) -> ChatResponse:
    """非流式：返回 JSON { "reply": "完整回复" }"""
    parts = []
    try:
        for chunk in agent.execute_stream(
            user_message=req.user_message,
            history=[{"role": m.role, "content": m.content} for m in req.history],
        ):
            parts.append(chunk)
        reply = "".join(parts).strip() if parts else ""
        return ChatResponse(reply=reply)
    except Exception as e:
        raise HTTPException(status_code=503, detail=f"推理服务暂时不可用：{e!s}")
