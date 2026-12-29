from __future__ import annotations

from collections import deque


class TreeNode:
    def __init__(self, data: int, left: TreeNode | None = None, right: TreeNode | None = None):
        self.data = data
        self.left = left
        self.right = right


def level_order(root: TreeNode | None) -> None:
    if root is None:
        return

    queue = deque([root])
    while queue:
        node = queue.popleft()
        print(f"[{node.data}] ", end="")

        if node.left is not None:
            queue.append(node.left)
        if node.right is not None:
            queue.append(node.right)
