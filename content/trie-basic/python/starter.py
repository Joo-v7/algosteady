from __future__ import annotations


ALPHABET_SIZE = 26
MAX_WORD_LENGTH = 32


class TrieNode:
    def __init__(self):
        self.is_end = False
        self.children = [None] * ALPHABET_SIZE


def create_node() -> TrieNode:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def insert_word(root: TrieNode, word: str) -> None:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def search_word(root: TrieNode, word: str) -> bool:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def delete_word(root: TrieNode, word: str) -> bool:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def clear_trie(root: TrieNode | None) -> None:
    # 함수 본문을 구현하세요.
    raise NotImplementedError
