from __future__ import annotations

class StackType:
    def __init__(self):
        self.data = []
        self.capacity = 0
        self.top = -1


def init_stack(s: StackType) -> None:
    s.top = -1
    s.capacity = 1
    s.data = [0]


def is_empty(s: StackType) -> bool:
    return s.top == -1


def is_full(s: StackType) -> bool:
    return s.top == s.capacity - 1


def push(s: StackType, item: int) -> None:
    if is_full(s):
        # 기존 값을 새 배열로 복사하고 용량을 두 배로 확장
        data = [0] * (s.capacity * 2)
        for index in range(s.top + 1):
            data[index] = s.data[index]
        s.data = data
        s.capacity *= 2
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
