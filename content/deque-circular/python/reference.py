from __future__ import annotations

MAX_QUEUE_SIZE = 5


class DequeType:
    def __init__(self):
        self.data = [0] * MAX_QUEUE_SIZE
        self.front = 0
        self.rear = 0


def init_deque(q: DequeType) -> None:
    q.front = 0
    q.rear = 0


def is_empty(q: DequeType) -> bool:
    return q.front == q.rear


def is_full(q: DequeType) -> bool:
    return (q.rear + 1) % MAX_QUEUE_SIZE == q.front


def add_front(q: DequeType, item: int) -> None:
    if is_full(q):
        raise OverflowError("덱이 가득 찼습니다.")
    q.data[q.front] = item
    q.front = (q.front - 1) % MAX_QUEUE_SIZE


def add_rear(q: DequeType, item: int) -> None:
    if is_full(q):
        raise OverflowError("덱이 가득 찼습니다.")
    q.rear = (q.rear + 1) % MAX_QUEUE_SIZE
    q.data[q.rear] = item


def delete_front(q: DequeType) -> int:
    if is_empty(q):
        raise IndexError("덱이 비어 있습니다.")
    q.front = (q.front + 1) % MAX_QUEUE_SIZE
    return q.data[q.front]


def delete_rear(q: DequeType) -> int:
    if is_empty(q):
        raise IndexError("덱이 비어 있습니다.")
    item = q.data[q.rear]
    q.rear = (q.rear - 1) % MAX_QUEUE_SIZE
    return item


def get_front(q: DequeType) -> int:
    if is_empty(q):
        raise IndexError("덱이 비어 있습니다.")
    return q.data[(q.front + 1) % MAX_QUEUE_SIZE]


def get_rear(q: DequeType) -> int:
    if is_empty(q):
        raise IndexError("덱이 비어 있습니다.")
    return q.data[q.rear]
