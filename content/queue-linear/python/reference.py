from __future__ import annotations

MAX_QUEUE_SIZE = 5


class QueueType:
    def __init__(self):
        self.data = [0] * MAX_QUEUE_SIZE
        self.front = -1
        self.rear = -1


def init_queue(q: QueueType) -> None:
    q.front = -1
    q.rear = -1


def is_empty(q: QueueType) -> bool:
    return q.front == q.rear


def is_full(q: QueueType) -> bool:
    return q.rear == MAX_QUEUE_SIZE - 1


def enqueue(q: QueueType, item: int) -> None:
    if is_full(q):
        raise OverflowError("큐가 가득 찼습니다.")
    q.rear += 1
    q.data[q.rear] = item


def dequeue(q: QueueType) -> int:
    if is_empty(q):
        raise IndexError("큐가 비어 있습니다.")
    q.front += 1
    return q.data[q.front]
