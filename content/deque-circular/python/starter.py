from __future__ import annotations

MAX_QUEUE_SIZE = 5


class DequeType:
    def __init__(self):
        self.data = [0] * MAX_QUEUE_SIZE
        self.front = 0
        self.rear = 0


def init_deque(q: DequeType) -> None:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def is_empty(q: DequeType) -> bool:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def is_full(q: DequeType) -> bool:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def add_front(q: DequeType, item: int) -> None:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def add_rear(q: DequeType, item: int) -> None:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def delete_front(q: DequeType) -> int:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def delete_rear(q: DequeType) -> int:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def get_front(q: DequeType) -> int:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def get_rear(q: DequeType) -> int:
    # 함수 본문을 구현하세요.
    raise NotImplementedError
