from __future__ import annotations


TABLE_SIZE = 7


class Element:
    def __init__(self, key: int):
        self.key = key


class ListNode:
    def __init__(self, item: Element, link: ListNode | None = None):
        self.item = item
        self.link = link


def hash_function(key: int) -> int:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def hash_chain_add(item: Element, ht: list[ListNode | None]) -> None:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def hash_chain_search(item: Element, ht: list[ListNode | None]) -> ListNode | None:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def hash_chain_delete(item: Element, ht: list[ListNode | None]) -> None:
    # 함수 본문을 구현하세요.
    raise NotImplementedError
