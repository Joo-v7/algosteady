from __future__ import annotations


class DListNode:
    def __init__(self, data: int = 0):
        self.data = data
        self.llink = None
        self.rlink = None


def init(phead: DListNode) -> None:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def dinsert(before: DListNode, value: int) -> None:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def ddelete(head: DListNode, removed: DListNode) -> None:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def print_dlist(phead: DListNode) -> None:
    # 함수 본문을 구현하세요.
    raise NotImplementedError
