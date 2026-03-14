from utils.config_handler import prompt_conf
from utils.logger_handler import logger
from utils.path_tool import get_abs_path

def load_system_prompt():
    try:
        system_prompt_path = get_abs_path(prompt_conf['main_prompt_path'])
    except KeyError as e:
        logger.error(f"[load_system_prompt]配置文件中缺少键: {e}")
        raise e
    
    try:
        return open(system_prompt_path, 'r', encoding='utf-8').read()
    except FileNotFoundError as e:
        logger.error(f"[load_system_prompt]系统提示词解析出错: {str(e)}")
        raise e
    
def load_rag_prompt():
    try:
        rag_prompt_path = get_abs_path(prompt_conf['rag_summarize_prompt_path'])
    except KeyError as e:
        logger.error(f"[load_rag_prompt]配置文件中缺少键: {e}")
        raise e
    
    try:
        return open(rag_prompt_path, 'r', encoding='utf-8').read()
    except FileNotFoundError as e:
        logger.error(f"[load_rag_prompt]RAG提示词解析出错: {str(e)}")
        raise e
    
def load_report_prompt():
    try:
        report_prompt_path = get_abs_path(prompt_conf['report_prompt_path'])
    except KeyError as e:
        logger.error(f"[load_report_prompt]配置文件中缺少键: {e}")
        raise e
    
    try:
        return open(report_prompt_path, 'r', encoding='utf-8').read()
    except FileNotFoundError as e:
        logger.error(f"[load_report_prompt]报告提示词解析出错: {str(e)}")
        raise e
    
    
if __name__ == "__main__":
    print("系统提示词:", load_system_prompt())
    print("RAG提示词:", load_rag_prompt())
    print("报告提示词:", load_report_prompt())