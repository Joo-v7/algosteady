from __future__ import annotations

MAX_QUEUE_SIZE = 5


class QueueType:
    def __init__(self):
        self.data = [0] * MAX_QUEUE_SIZE
        self.front = 0
        self.rear = 0


def init_queue(q: QueueType) -> None:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def is_empty(q: QueueType) -> bool:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def is_full(q: QueueType) -> bool:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def enqueue(q: QueueType, item: int) -> None:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def dequeue(q: QueueType) -> int:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def peek(q: QueueType) -> int:
    # 함수 본문을 구현하세요.
    raise NotImplementedError
