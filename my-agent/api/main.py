# -*- coding: utf-8 -*-
"""
my-agent HTTP 服务入口。
与设计说明一致：POST /api/v1/chat，接收 session_id、user_message、history、options.stream。
"""

import os
import sys

CURRENT_DIR = os.path.dirname(os.path.abspath(__file__))
PROJECT_ROOT = os.path.dirname(CURRENT_DIR)
if PROJECT_ROOT not in sys.path:
    sys.path.insert(0, PROJECT_ROOT)

import uvicorn
from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

# 最先初始化 default logger，保证所有模块（含 FastAPI 路由内）的 logger 都写入同一日志文件
from utils.logger_handler import get_logger
logger = get_logger("default")

from api.chat_router import router as chat_router

app = FastAPI(
    title="my-agent Chat API",
    description="无状态推理服务：历史 + 当前输入 → 回复",
    version="1.0.0",
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

app.include_router(chat_router)


@app.on_event("startup")
def on_startup():
    """启动时写一条日志并输出当前日志文件路径，便于确认 logger 是否生效"""
    from utils.logger_handler import LOG_ROOT
    import datetime
    log_path = os.path.join(LOG_ROOT, f"default_{datetime.datetime.now().strftime('%Y-%m-%d')}.log")
    logger.info("[FastAPI] 应用已启动，日志文件: %s", log_path)


@app.get("/health")
def health():
    logger.info("[FastAPI] GET /health 被调用")
    return {"status": "ok"}


def main():
    port = int(os.environ.get("AGENT_HTTP_PORT", "8000"))
    host = os.environ.get("AGENT_HTTP_HOST", "0.0.0.0")
    logger.info("[FastAPI] 服务启动中 host=%s port=%s", host, port)
    uvicorn.run(
        "api.main:app",
        host=host,
        port=port,
        reload=os.environ.get("AGENT_HTTP_RELOAD", "0") == "1",
    )


if __name__ == "__main__":
    main()
