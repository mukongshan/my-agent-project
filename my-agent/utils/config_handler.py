import yaml
from utils.path_tool import get_abs_path

def load_rag_config(config_path: str = get_abs_path('config/rag_config.yml'), encoding: str = 'utf-8'):
    with open(get_abs_path(config_path), 'r', encoding=encoding) as f:
        config = yaml.load(f, Loader=yaml.FullLoader)
    return config

def load_chroma_config(config_path: str = get_abs_path('config/chroma_config.yml'), encoding: str = 'utf-8'):
    with open(get_abs_path(config_path), 'r', encoding=encoding) as f:
        config = yaml.load(f, Loader=yaml.FullLoader)
    return config

def load_prompt_config(config_path: str = get_abs_path('config/prompt_config.yml'), encoding: str = 'utf-8'):
    with open(get_abs_path(config_path), 'r', encoding=encoding) as f:
        config = yaml.load(f, Loader=yaml.FullLoader)
    return config

def load_agent_config(config_path: str = get_abs_path('config/agent_config.yml'), encoding: str = 'utf-8'):
    with open(get_abs_path(config_path), 'r', encoding=encoding) as f:
        config = yaml.load(f, Loader=yaml.FullLoader)
    return config

rag_conf = load_rag_config()
chroma_conf = load_chroma_config()
prompt_conf = load_prompt_config()
agent_conf = load_agent_config()

if __name__ == "__main__":
    print("RAG Config:", rag_conf)
    print("Chroma Config:", chroma_conf)
    print("Prompt Config:", prompt_conf)
    print("Agent Config:", agent_conf)