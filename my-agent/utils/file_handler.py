import hashlib
import os
from utils.logger_handler import logger
from langchain_core.documents import Document
from langchain_community.document_loaders import PyPDFLoader, TextLoader

"""
获取文件的md5值
"""
def get_file_md5_hex(file_path):
    if not os.path.exists(file_path):
        logger.error(f"[get_file_md5_hex]文件不存在: {file_path}")
        return
    
    if not os.path.isfile(file_path):
        logger.error(f"[get_file_md5_hex]路径不是文件: {file_path}")
        return
    
    md5_obj = hashlib.md5()

    chunk_size = 4096
    try:
        with open(file_path, 'rb') as f:
            while True:
                chunk = f.read(chunk_size)
                if not chunk:
                    break
                md5_obj.update(chunk)
            md5_hex = md5_obj.hexdigest()
            return md5_hex
    except Exception as e:
        logger.error(f"[get_file_md5_hex]计算文件md5值时发生错误。文件:  {file_path}, 错误: {e}")
        return


"""
获取文件列表，支持指定允许的文件类型
"""
def listdirr_with_allowed_type(path: str, allowed_types: tuple[str]):
    files = []

    if not os.path.isdir(path):
        logger.error(f"[listdirr_with_allowed_type]路径不是目录: {path}")
        return tuple(files)

    for filename in os.listdir(path):
        if filename.endswith(allowed_types):
            files.append(os.path.join(path, filename))

    return tuple(files)

def pdf_loader(file_path: str, passwd=None) -> list[Document]:
    loader = PyPDFLoader(file_path, password=passwd)
    return loader.load()

def txt_loader(file_path: str) -> list[Document]:
    loader = TextLoader(file_path, encoding='utf-8')
    return loader.load()

def docx_loader(file_path: str) -> list[Document]:
    try:
        from langchain_community.document_loaders import Docx2txtLoader
    except ImportError:
        logger.error("[docx_loader]缺少 Docx2txtLoader 依赖，请安装 docx2txt")
        return []

    loader = Docx2txtLoader(file_path)
    return loader.load()

def xlsx_loader(file_path: str) -> list[Document]:
    try:
        from openpyxl import load_workbook
    except ImportError:
        logger.error("[xlsx_loader]缺少 openpyxl 依赖，请安装 openpyxl")
        return []

    documents: list[Document] = []
    try:
        workbook = load_workbook(file_path, data_only=True, read_only=True)

        for sheet in workbook.worksheets:
            lines: list[str] = []
            for row in sheet.iter_rows(values_only=True):
                row_values = [str(cell).strip() for cell in row if cell is not None and str(cell).strip()]
                if row_values:
                    lines.append(" | ".join(row_values))

            if lines:
                documents.append(
                    Document(
                        page_content="\n".join(lines),
                        metadata={"source": file_path, "sheet_name": sheet.title}
                    )
                )

        workbook.close()
        if not documents:
            logger.warning(f"[xlsx_loader]未提取到有效内容: {file_path}")
        return documents
    except Exception as e:
        logger.error(f"[xlsx_loader]读取 xlsx 文件失败。文件: {file_path}, 错误: {e}")
        return []

def load_file_by_type(file_path: str) -> list[Document]:
    ext = os.path.splitext(file_path)[1].lower()

    if ext == '.pdf':
        return pdf_loader(file_path)

    if ext == '.docx':
        return docx_loader(file_path)

    if ext == '.xlsx':
        return xlsx_loader(file_path)

    # 统一处理常见文本类文件
    if ext in {'.txt', '.md', '.csv', '.json', '.html', '.htm'}:
        return txt_loader(file_path)

    logger.warning(f"[load_file_by_type]不支持的文件类型: {file_path}")
    return []
