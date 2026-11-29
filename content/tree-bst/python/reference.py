from __future__ import annotations


class TreeNode:
    def __init__(self, key: int, left: TreeNode | None = None, right: TreeNode | None = None):
        self.key = key
        self.left = left
        self.right = right


def search(node: TreeNode | None, key: int) -> TreeNode | None:
    if node is None:
        return None
    if key == node.key:
        return node
    if key < node.key:
        return search(node.left, key)
    return search(node.right, key)


def new_node(item: int) -> TreeNode:
    return TreeNode(item)


def insert_node(node: TreeNode | None, key: int) -> TreeNode:
    if node is None:
        return new_node(key)
    if key < node.key:
        node.left = insert_node(node.left, key)
    elif key > node.key:
        node.right = insert_node(node.right, key)
    return node


def min_value_node(node: TreeNode) -> TreeNode:
    while node.left is not None:
        node = node.left
    return node


def delete_node(root: TreeNode | None, key: int) -> TreeNode | None:
    if root is None:
        return None
    if key < root.key:
        root.left = delete_node(root.left, key)
    elif key > root.key:
        root.right = delete_node(root.right, key)
    else:
        if root.left is None:
            return root.right
        if root.right is None:
            return root.left
        # 오른쪽 서브트리의 최솟값으로 대체한 뒤 후계자 제거
        successor = min_value_node(root.right)
        root.key = successor.key
        root.right = delete_node(root.right, successor.key)
    return root
