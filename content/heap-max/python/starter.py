class Element:
    def __init__(self, key: int):
        self.key = key


MAX_ELEMENT = 200


class HeapType:
    def __init__(self):
        self.heap = [None] * MAX_ELEMENT
        self.heap_size = 0


def init(h: HeapType) -> None:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def insert_max_heap(h: HeapType, item: Element) -> None:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def delete_max_heap(h: HeapType) -> Element:
    # 함수 본문을 구현하세요.
    raise NotImplementedError
