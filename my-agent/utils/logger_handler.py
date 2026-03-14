import datetime
import logging
import os

from utils.path_tool import get_abs_path
from datetime import datetime

# 配置日志根目录
LOG_ROOT = get_abs_path("logs")

# 创建日志根目录（如果不存在）
os.makedirs(LOG_ROOT, exist_ok=True)

DEFAULT_LOG_FORMAT = logging.Formatter(
    '[%(levelname)s]  %(asctime)s - %(name)s - %(filename)s:%(lineno)d - %(message)s'
)

def _has_our_file_handler(logger: logging.Logger) -> bool:
    """检查 logger 是否已有写入 LOG_ROOT 的文件处理器（避免重复添加）"""
    for h in logger.handlers:
        if isinstance(h, logging.FileHandler) and getattr(h, "baseFilename", "").replace("\\", "/").startswith(LOG_ROOT.replace("\\", "/")):
            return True
    return False


def get_logger(
        name: str = "default",
        console_level: int =logging.INFO,
        file_level: int =logging.DEBUG,
        log_file: str = None
        ) -> logging.Logger:
    """
    获取配置好的日志记录器
    :param name: 日志记录器名称
    :param console_level: 控制台日志级别
    :param file_level: 文件日志级别
    :param log_file: 日志文件路径（相对于日志根目录）
    :return: 配置好的日志记录器
    """
    logger = logging.getLogger(name)
    logger.setLevel(min(console_level, file_level))  # 使用 console/file 中较低级别，确保 INFO 等能写入文件

    # 若已有我们自己的文件处理器，仅确保级别后返回，避免重复添加
    if _has_our_file_handler(logger):
        return logger

    # 创建控制台处理器（仅当尚无我们自己的文件处理器时一起配置，避免重复）
    has_stream = any(isinstance(h, logging.StreamHandler) and not isinstance(h, logging.FileHandler) for h in logger.handlers)
    if not has_stream:
        console_handler = logging.StreamHandler()
        console_handler.setLevel(console_level)
        console_handler.setFormatter(DEFAULT_LOG_FORMAT)
        logger.addHandler(console_handler)

    # 创建文件处理器
    if not log_file:
        log_file = os.path.join(LOG_ROOT, f"{name}_{datetime.now().strftime('%Y-%m-%d')}.log")

    file_handler = logging.FileHandler(log_file, encoding='utf-8')
    file_handler.setLevel(file_level)
    file_handler.setFormatter(DEFAULT_LOG_FORMAT)
    logger.addHandler(file_handler)

    return logger

# 创建默认日志记录器
logger = get_logger()

if __name__ == "__main__":
    # 测试日志记录器
    logger.debug("这是一个调试消息")
    logger.info("这是一个信息消息")
    logger.warning("这是一个警告消息")
    logger.error("这是一个错误消息")
    logger.critical("这是一个严重错误消息")