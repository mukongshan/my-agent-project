from langchain.agents.middleware import AgentState, ModelRequest, before_model, dynamic_prompt, wrap_tool_call
from langchain.tools.tool_node import ToolCallRequest
from typing import Callable
from langgraph.types import Command
from langchain_core.messages import ToolMessage
from utils.logger_handler import logger
from langgraph.runtime import Runtime
from utils.prompt_loader import load_report_prompt, load_system_prompt

"""
工具执行的监控
"""
@wrap_tool_call
def monitor_tool(
    request: ToolCallRequest,
    handler: Callable[[ToolCallRequest], ToolMessage | Command],
    ) -> ToolMessage | Command:
    logger.info(f"[monitor_tool]工具 {request.tool_call['name']} 开始执行，传入参数: {request.tool_call['args']}")

    try:
        result = handler(request)
        logger.info(f"[monitor_tool]工具 {request.tool_call['name']} 执行完成.")
        
        if request.tool_call['name'] == "fill_context_for_report":
            request.runtime.context['report'] = True

        return result
    except Exception as e:
        logger.error(f"[monitor_tool]工具 {request.tool_call['name']} 执行失败，错误: {e}")
        raise e


"""
模型执行前输出日志
"""
@before_model
def log_before_model(
    state: AgentState,
    runtime: Runtime
) -> None:
    messages = state["messages"]
    logger.info(f"[log_before_model]即将调用模型，包含{len(messages)}条消息。")
    logger.debug(f"[log_before_model]{type(messages[0])} | {messages[-1].content}")
    return None

@dynamic_prompt # 每一次模型调用前动态生成prompt
def report_prompt_switch(request: ModelRequest) -> str:
    is_report = request.runtime.context.get('report', False)
    if is_report:
        logger.info("[report_prompt_switch]检测到报告生成场景，切换为报告生成专用提示词。")
        return load_report_prompt()
    else:
        logger.info("[report_prompt_switch]非报告生成场景，使用默认提示词。")
        return load_system_prompt()

