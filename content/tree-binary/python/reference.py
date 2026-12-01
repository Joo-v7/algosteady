from __future__ import annotations


class TreeNode:
    def __init__(self, data: int, left: TreeNode | None = None, right: TreeNode | None = None):
        self.data = data
        self.left = left
        self.right = right


def create_node(data: int, left: TreeNode | None, right: TreeNode | None) -> TreeNode:
    return TreeNode(data, left, right)
