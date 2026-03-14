"""
为整个工程提供统一的绝对路径
"""

import os

def get_project_root():
    """
    获取项目根目录的绝对路径
    """
    current_file = os.path.abspath(__file__)
    current_dir = os.path.dirname(current_file)
    project_root = os.path.dirname(current_dir)
    return project_root

def get_abs_path(relative_path: str) -> str:
    """
    将相对路径转换为绝对路径
    :param relative_path: 相对于项目根目录的路径
    :return: 绝对路径
    """
    project_root = get_project_root()
    abs_path = os.path.join(project_root, relative_path)
    return abs_path

if __name__ == "__main__":
    # 测试路径工具
    print("项目根目录:", get_project_root())
    print("绝对路径示例:", get_abs_path("data/sample.txt"))