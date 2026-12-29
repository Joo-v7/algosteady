from __future__ import annotations


class DequeNode:
    def __init__(self, data: int, llink: DequeNode | None = None, rlink: DequeNode | None = None):
        self.data = data
        self.llink = llink
        self.rlink = rlink


class LinkedDequeType:
    def __init__(self):
        self.front = None
        self.rear = None


def init_deque(q: LinkedDequeType) -> None:
    q.front = None
    q.rear = None


def is_empty(q: LinkedDequeType) -> bool:
    return q.front is None


def is_full(q: LinkedDequeType) -> bool:
    return False


def add_front(q: LinkedDequeType, item: int) -> None:
    node = DequeNode(item, None, q.front)
    if is_empty(q):
        q.rear = node
    else:
        q.front.llink = node
    q.front = node


def add_rear(q: LinkedDequeType, item: int) -> None:
    node = DequeNode(item, q.rear, None)
    if is_empty(q):
        q.front = node
    else:
        q.rear.rlink = node
    q.rear = node


def delete_front(q: LinkedDequeType) -> int:
    if is_empty(q):
        raise IndexError("덱이 비어 있습니다.")

    item = q.front.data
    q.front = q.front.rlink
    if q.front is None:
        q.rear = None
    else:
        q.front.llink = None

    return item


def delete_rear(q: LinkedDequeType) -> int:
    if is_empty(q):
        raise IndexError("덱이 비어 있습니다.")

    item = q.rear.data
    q.rear = q.rear.llink
    if q.rear is None:
        q.front = None
    else:
        q.rear.rlink = None

    return item


def get_front(q: LinkedDequeType) -> int:
    if is_empty(q):
        raise IndexError("덱이 비어 있습니다.")
    return q.front.data


def get_rear(q: LinkedDequeType) -> int:
    if is_empty(q):
        raise IndexError("덱이 비어 있습니다.")
    return q.rear.data
