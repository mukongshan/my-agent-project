# my-agent HTTP API

与《Agent 接入 Java 与前端设计说明》一致，提供无状态对话接口。

## 启动

```bash
# 在 my-agent 项目根目录
pip install -r requirements-api.txt   # 若尚未安装
python -m api.main
# 或
AGENT_HTTP_PORT=8000 python -m api.main
```

默认监听 `http://0.0.0.0:8000`。

## 接口

- **POST /api/v1/chat**  
  - Body: `{ "session_id", "user_message", "history": [{ "role", "content" }], "options": { "stream": true } }`  
  - 流式：`Content-Type: text/event-stream`，每行 `data: {"content": "片段"}`，结束 `data: {"done": true}`  
  - 非流式：`{ "reply": "完整回复" }`

- **GET /health**  
  - 健康检查

## 配置

- 环境变量：`AGENT_HTTP_PORT`、`AGENT_HTTP_HOST`、`AGENT_HTTP_RELOAD`（开发时=1 热重载）
