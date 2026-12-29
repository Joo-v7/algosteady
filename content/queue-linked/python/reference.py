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
    q.front = None
    q.rear = None


def is_empty(q: LinkedQueueType) -> bool:
    return q.front is None


def is_full(q: LinkedQueueType) -> bool:
    return False


def enqueue(q: LinkedQueueType, item: int) -> None:
    node = QueueNode(item)
    if is_empty(q):
        q.front = node
    else:
        q.rear.link = node
    q.rear = node


def dequeue(q: LinkedQueueType) -> int:
    if is_empty(q):
        raise IndexError("큐가 비어 있습니다.")

    item = q.front.data
    q.front = q.front.link
    if q.front is None:
        q.rear = None
    return item


def print_queue(q: LinkedQueueType) -> None:
    node = q.front
    while node is not None:
        print(f"{node.data}->", end="")
        node = node.link
    print("None")
