import os
import sys

CURRENT_DIR = os.path.dirname(os.path.abspath(__file__))
PROJECT_ROOT = os.path.dirname(CURRENT_DIR)
if PROJECT_ROOT not in sys.path:
    sys.path.insert(0, PROJECT_ROOT)

from langchain_chroma import Chroma
from langchain_text_splitters import RecursiveCharacterTextSplitter
from model.factory import embed_model
from langchain_core.documents import Document


from utils.config_handler import chroma_conf
from utils.file_handler import get_file_md5_hex, listdirr_with_allowed_type, load_file_by_type
from utils.path_tool import get_abs_path
from utils.logger_handler import logger

class VectorStoreService:
    def __init__(self):
        self.vector_store = Chroma(
            collection_name=chroma_conf['collection_name'],
            embedding_function=embed_model, 
            persist_directory=chroma_conf['persist_directory']
            )
        
        self.spliter = RecursiveCharacterTextSplitter(
            chunk_size=chroma_conf['chunk_size'],
            chunk_overlap=chroma_conf['chunk_overlap'],
            separators=chroma_conf['separators'],
            length_function=len
        )

    def get_retriever(self, top_k: int = chroma_conf['k']) -> Chroma.as_retriever:
        return self.vector_store.as_retriever(search_kwargs={"k": top_k})
    
    def load_documents(self):
        """
        从文件中加载文档并进行分块处理
        要计算文档的md5值，判断是否已经存在于向量数据库中，如果存在则跳过，否则进行分块处理并存储到向量数据库中
        """

        def check_md5_hex(md5_hex: str) -> bool:
            if not os.path.exists(get_abs_path(chroma_conf['md5_hex_store_path'])):
                open(get_abs_path(chroma_conf['md5_hex_store_path']), 'w', encoding='utf-8').close()
                return False
            
            with open(get_abs_path(chroma_conf['md5_hex_store_path']), 'r', encoding='utf-8') as f:
                for line in f.readlines():
                    if line.strip() == md5_hex:
                        return True
                return False
            
        def save_md5_hex(md5_hex: str):
            with open(get_abs_path(chroma_conf['md5_hex_store_path']), 'a', encoding='utf-8') as f:
                f.write(md5_hex + '\n')

        def get_file_documents(file_path: str) -> list[Document]:
            return load_file_by_type(file_path)
            
        allowed_file_path = listdirr_with_allowed_type(
            get_abs_path(chroma_conf['data_path']), 
            tuple(chroma_conf['allowed_file_types'])
            )
        
        for file_path in allowed_file_path:
            md5_hex = get_file_md5_hex(file_path)
            if not md5_hex:
                logger.error(f"[load_documents]无法计算文件md5值，跳过文件: {file_path}")
                continue
            
            if check_md5_hex(md5_hex):
                logger.info(f"[load_documents]文件已存在于向量数据库中，跳过文件: {file_path}")
                continue
            
            try:
                documents = get_file_documents(file_path)
                if not documents:
                    logger.warning(f"[load_documents]未能提取有效内容，跳过文件: {file_path}")
                    continue
            
                split_documents = self.spliter.split_documents(documents)
                
                if not split_documents:
                    logger.warning(f"[load_documents]未能分块处理文档，跳过文件: {file_path}")
                    continue

                self.vector_store.add_documents(split_documents)

                save_md5_hex(md5_hex)

                logger.info(f"[load_documents]成功处理文件并存储到向量数据库: {file_path}")
            except Exception as e:
                # exc_info=True参数可以在日志中输出完整的异常堆栈信息，方便调试
                logger.error(f"[load_documents]处理文件时发生错误，跳过文件: {file_path}, 错误: {e}", exc_info=True)
                continue


if __name__ == "__main__":
    vector_store_service = VectorStoreService()
    vector_store_service.load_documents()
    retriever = vector_store_service.get_retriever()
    res = retriever.invoke("Self-cleaning function: Is there an automatic cleaning function? If so, how does it work?")
    for r in res:
        print("=" * 20)
        print(r.page_content)
        print("=" * 20)