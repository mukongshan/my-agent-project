import os, sys
CURRENT_DIR = os.path.dirname(os.path.abspath(__file__))
PROJECT_ROOT = os.path.dirname(CURRENT_DIR)
if PROJECT_ROOT not in sys.path:
    sys.path.insert(0, PROJECT_ROOT)

from langchain.agents import create_agent
from langchain_core.messages import AIMessage
from model.factory import chat_model
from utils.prompt_loader import load_system_prompt
from agent.tools.agent_tools import *
from agent.tools.middleware import *


class ReactAgent:
    def __init__(self):
        self.agent = create_agent(
            model=chat_model,
            system_prompt=load_system_prompt(),
            tools=[rag_summarize, get_weather, get_user_location, get_user_id,
                  get_current_month, fetch_external_data, fill_context_for_report],
            middleware=[monitor_tool, log_before_model, report_prompt_switch],
        )

    def execute_stream(self, user_message, history=None):
        """
        支持历史消息的流式执行。
        :param user_message: 用户本轮输入
        :param history: 历史消息列表 [{"role": "user"|"assistant", "content": "..."}, ...]
        """
        if history is None:
            history = []
        messages = list(history) + [{"role": "user", "content": user_message}]

        input_dict = {"messages": messages}

        res = self.agent.stream(input_dict, stream_mode="values", context={"report": False})
        last_content = ""
        for chunk in res:
            latest_message = chunk["messages"][-1]
            if isinstance(latest_message, AIMessage) and latest_message.content:
                content = latest_message.content
                if content.startswith(last_content):
                    delta = content[len(last_content):]
                    if delta:
                        yield delta
                last_content = content

    def execute_stream_legacy(self, query):
        """兼容仅传 query 的旧用法（如 Streamlit）"""
        return self.execute_stream(user_message=query, history=[])


if __name__ == "__main__":
    agent = ReactAgent()
    for output in agent.execute_stream("请总结一下关于扫地机器人的相关信息"):
        print(output, end="")