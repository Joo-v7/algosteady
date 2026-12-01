from __future__ import annotations

class StackNode:
    def __init__(self, data: int, link: StackNode | None = None):
        self.data = data
        self.link = link


class LinkedStackType:
    def __init__(self):
        self.top = None


def init(s: LinkedStackType) -> None:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def is_empty(s: LinkedStackType) -> bool:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def is_full(s: LinkedStackType) -> bool:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def push(s: LinkedStackType, item: int) -> None:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def pop(s: LinkedStackType) -> int:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def peek(s: LinkedStackType) -> int:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def print_stack(s: LinkedStackType) -> None:
    # 함수 본문을 구현하세요.
    raise NotImplementedError
