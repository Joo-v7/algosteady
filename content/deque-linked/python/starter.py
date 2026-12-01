from __future__ import annotations

class DequeNode:
    def __init__(self, data: int, llink: DequeNode | None = None, rlink: DequeNode | None = None):
        self.data = data
        self.llink = llink
        self.rlink = rlink


class LinkedDequeType:
    def __init__(self):
        self.front = None
        self.rear = None


def init_deque(q: LinkedDequeType) -> None:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def is_empty(q: LinkedDequeType) -> bool:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def is_full(q: LinkedDequeType) -> bool:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def add_front(q: LinkedDequeType, item: int) -> None:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def add_rear(q: LinkedDequeType, item: int) -> None:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def delete_front(q: LinkedDequeType) -> int:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def delete_rear(q: LinkedDequeType) -> int:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def get_front(q: LinkedDequeType) -> int:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def get_rear(q: LinkedDequeType) -> int:
    # 함수 본문을 구현하세요.
    raise NotImplementedError
