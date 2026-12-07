from __future__ import annotations

MAX_QUEUE_SIZE = 5


class QueueType:
    def __init__(self):
        self.data = [0] * MAX_QUEUE_SIZE
        self.front = 0
        self.rear = 0


def init_queue(q: QueueType) -> None:
    q.front = 0
    q.rear = 0


def is_empty(q: QueueType) -> bool:
    return q.front == q.rear


def is_full(q: QueueType) -> bool:
    return (q.rear + 1) % MAX_QUEUE_SIZE == q.front


def enqueue(q: QueueType, item: int) -> None:
    if is_full(q):
        raise OverflowError("큐가 가득 찼습니다.")
    q.rear = (q.rear + 1) % MAX_QUEUE_SIZE
    q.data[q.rear] = item


def dequeue(q: QueueType) -> int:
    if is_empty(q):
        raise IndexError("큐가 비어 있습니다.")
    q.front = (q.front + 1) % MAX_QUEUE_SIZE
    return q.data[q.front]


def peek(q: QueueType) -> int:
    if is_empty(q):
        raise IndexError("큐가 비어 있습니다.")
    return q.data[(q.front + 1) % MAX_QUEUE_SIZE]
