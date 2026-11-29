from __future__ import annotations


class ListNode:
    def __init__(self, data: int, link: ListNode | None = None):
        self.data = data
        self.link = link


def insert_first(head: ListNode | None, value: int) -> ListNode:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def insert(head: ListNode, pre: ListNode, value: int) -> ListNode:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def delete_first(head: ListNode | None) -> ListNode | None:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def delete(head: ListNode, pre: ListNode) -> ListNode:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def print_list(head: ListNode | None) -> None:
    # 함수 본문을 구현하세요.
    raise NotImplementedError
