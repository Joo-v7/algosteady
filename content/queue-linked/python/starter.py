from __future__ import annotations

class QueueNode:
    def __init__(self, data: int, link: QueueNode | None = None):
        self.data = data
        self.link = link


class LinkedQueueType:
    def __init__(self):
        self.front = None
        self.rear = None


def init(q: LinkedQueueType) -> None:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def is_empty(q: LinkedQueueType) -> bool:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def is_full(q: LinkedQueueType) -> bool:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def enqueue(q: LinkedQueueType, item: int) -> None:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def dequeue(q: LinkedQueueType) -> int:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def print_queue(q: LinkedQueueType) -> None:
    # 함수 본문을 구현하세요.
    raise NotImplementedError
