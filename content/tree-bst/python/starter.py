from __future__ import annotations


class TreeNode:
    def __init__(self, key: int, left: TreeNode | None = None, right: TreeNode | None = None):
        self.key = key
        self.left = left
        self.right = right


def search(node: TreeNode | None, key: int) -> TreeNode | None:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def new_node(item: int) -> TreeNode:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def insert_node(node: TreeNode | None, key: int) -> TreeNode:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def min_value_node(node: TreeNode) -> TreeNode:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def delete_node(root: TreeNode | None, key: int) -> TreeNode | None:
    # 함수 본문을 구현하세요.
    raise NotImplementedError
