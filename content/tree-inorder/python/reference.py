from __future__ import annotations


class TreeNode:
    def __init__(self, data: int, left: TreeNode | None = None, right: TreeNode | None = None):
        self.data = data
        self.left = left
        self.right = right


def inorder(root: TreeNode | None) -> None:
    if root is None:
        return

    inorder(root.left)
    print(f"[{root.data}] ", end="")
    inorder(root.right)
