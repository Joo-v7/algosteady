from __future__ import annotations


class TreeNode:
    def __init__(self, data: int, left: TreeNode | None = None, right: TreeNode | None = None):
        self.data = data
        self.left = left
        self.right = right


def postorder(root: TreeNode | None) -> None:
    if root is None:
        return

    postorder(root.left)
    postorder(root.right)
    print(f"[{root.data}] ", end="")
