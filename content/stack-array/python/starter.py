from __future__ import annotations

MAX_STACK_SIZE = 100


class StackType:
    def __init__(self):
        self.data = [0] * MAX_STACK_SIZE
        self.top = -1


def init_stack(s: StackType) -> None:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def is_empty(s: StackType) -> bool:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def is_full(s: StackType) -> bool:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def push(s: StackType, item: int) -> None:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def pop(s: StackType) -> int:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def peek(s: StackType) -> int:
    # 함수 본문을 구현하세요.
    raise NotImplementedError
