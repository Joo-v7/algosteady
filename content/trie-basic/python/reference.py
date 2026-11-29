from __future__ import annotations


ALPHABET_SIZE = 26
MAX_WORD_LENGTH = 32


class TrieNode:
    def __init__(self):
        self.is_end = False
        self.children = [None] * ALPHABET_SIZE


def create_node() -> TrieNode:
    return TrieNode()


def insert_word(root: TrieNode, word: str) -> None:
    node = root
    for character in word:
        index = ord(character) - ord("a")
        if node.children[index] is None:
            node.children[index] = create_node()
        node = node.children[index]
    node.is_end = True


def search_word(root: TrieNode, word: str) -> bool:
    node = root
    for character in word:
        index = ord(character) - ord("a")
        if node.children[index] is None:
            return False
        node = node.children[index]
    return bool(node.is_end)


def delete_word(root: TrieNode, word: str) -> bool:
    def remove(node: TrieNode, depth: int) -> bool:
        if depth == len(word):
            if not node.is_end:
                return False
            node.is_end = False
            return True
        index = ord(word[depth]) - ord("a")
        child = node.children[index]
        if child is None:
            return False
        removed = remove(child, depth + 1)
        # 다른 단어가 사용하지 않는 접미 경로의 참조 제거
        if removed and not child.is_end and not any(child.children):
            node.children[index] = None
        return removed

    return remove(root, 0)


def clear_trie(root: TrieNode | None) -> None:
    if root is None:
        return
    root.is_end = False
    for index in range(ALPHABET_SIZE):
        root.children[index] = None
