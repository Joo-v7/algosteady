from __future__ import annotations


class TreeNode:
    def __init__(self, data: int, left: TreeNode | None = None, right: TreeNode | None = None):
        self.data = data
        self.left = left
        self.right = right


def preorder(root: TreeNode | None) -> None:
    if root is None:
        return

    print(f"[{root.data}] ", end="")
    preorder(root.left)
    preorder(root.right)
