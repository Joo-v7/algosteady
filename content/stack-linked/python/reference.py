from __future__ import annotations


class StackNode:
    def __init__(self, data: int, link: StackNode | None = None):
        self.data = data
        self.link = link


class LinkedStackType:
    def __init__(self):
        self.top = None


def init(s: LinkedStackType) -> None:
    s.top = None


def is_empty(s: LinkedStackType) -> bool:
    return s.top is None


def is_full(s: LinkedStackType) -> bool:
    return False


def push(s: LinkedStackType, item: int) -> None:
    s.top = StackNode(item, s.top)


def pop(s: LinkedStackType) -> int:
    if is_empty(s):
        raise IndexError("스택이 비어 있습니다.")
    item = s.top.data
    s.top = s.top.link
    return item


def peek(s: LinkedStackType) -> int:
    if is_empty(s):
        raise IndexError("스택이 비어 있습니다.")
    return s.top.data


def print_stack(s: LinkedStackType) -> None:
    node = s.top
    while node is not None:
        print(f"{node.data}->", end="")
        node = node.link
    print("None")
