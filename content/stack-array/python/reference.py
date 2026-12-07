from __future__ import annotations

MAX_STACK_SIZE = 100


class StackType:
    def __init__(self):
        self.data = [0] * MAX_STACK_SIZE
        self.top = -1


def init_stack(s: StackType) -> None:
    s.top = -1


def is_empty(s: StackType) -> bool:
    return s.top == -1


def is_full(s: StackType) -> bool:
    return s.top == MAX_STACK_SIZE - 1


def push(s: StackType, item: int) -> None:
    if is_full(s):
        raise OverflowError("스택이 가득 찼습니다.")
    s.top += 1
    s.data[s.top] = item


def pop(s: StackType) -> int:
    if is_empty(s):
        raise IndexError("스택이 비어 있습니다.")
    item = s.data[s.top]
    s.top -= 1
    return item


def peek(s: StackType) -> int:
    if is_empty(s):
        raise IndexError("스택이 비어 있습니다.")
    return s.data[s.top]
