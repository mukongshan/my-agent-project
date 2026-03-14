"""
总结服务类：用户提问时，调用该类的方法进行总结和回答生成。
"""
import os
import sys


CURRENT_DIR = os.path.dirname(os.path.abspath(__file__))
PROJECT_ROOT = os.path.dirname(CURRENT_DIR)
if PROJECT_ROOT not in sys.path:
    sys.path.insert(0, PROJECT_ROOT)

from rag.vector_store import VectorStoreService
from utils.logger_handler import logger
from utils.prompt_loader import load_rag_prompt
from langchain_core.prompts import PromptTemplate
from model.factory import chat_model
from langchain_core.output_parsers import StrOutputParser

class RagSummarizeService:
    def __init__(self):
        self.vector_store_service = VectorStoreService()
        self.retriever = self.vector_store_service.get_retriever()
        self.prompt_text = load_rag_prompt()
        self.prompt_template = PromptTemplate.from_template(self.prompt_text)
        self.model = chat_model
        self.chain = self._init_chain()

    def _init_chain(self):
        chain = self.prompt_template | self.model | StrOutputParser()
        return chain

    def retriver_docs(self, query: str):
        try:
            docs = self.retriever.invoke(query)
            return docs
        except Exception as e:
            logger.error(f"[retriver_docs]检索相关文档时发生错误。查询: {query}, 错误: {e}")
            return []
        
    def rag_summarize(self, query: str):
        docs = self.retriver_docs(query)
        if not docs:
            logger.warning(f"[rag_summarize]未检索到相关文档。查询: {query}")
            return "抱歉，我无法找到相关信息来回答您的问题。"
        
        context = ""
        counter = 0
        for doc in docs:
            counter += 1
            context += f"[参考资料{counter}]:\n资料内容: {doc.page_content}\n资料源数据: {doc.metadata}\n"
            

        try:
            response = self.chain.invoke({"input": query, "context": context})
            return response
        except Exception as e:
            logger.error(f"[rag_summarize]生成总结时发生错误。查询: {query}, 错误: {e}")
            return "抱歉，在生成回答时发生了错误。请稍后再试。"
        
if __name__ == "__main__":
    rag_service = RagSummarizeService()
    query = "Self-cleaning function: Is there an automatic cleaning function? If so, how does it work?"
    answer = rag_service.rag_summarize(query)
    print("用户提问:", query)
    print("RAG总结回答:", answer)