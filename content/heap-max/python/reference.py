class Element:
    def __init__(self, key: int):
        self.key = key


MAX_ELEMENT = 200


class HeapType:
    def __init__(self):
        self.heap = [None] * MAX_ELEMENT
        self.heap_size = 0


def init(h: HeapType) -> None:
    h.heap_size = 0


def insert_max_heap(h: HeapType, item: Element) -> None:
    if h.heap_size == MAX_ELEMENT - 1:
        raise OverflowError("힙이 가득 찼습니다.")

    h.heap_size += 1
    index = h.heap_size
    while index != 1 and item.key > h.heap[index // 2].key:
        h.heap[index] = h.heap[index // 2]
        index //= 2
    h.heap[index] = item


def delete_max_heap(h: HeapType) -> Element:
    if h.heap_size == 0:
        raise IndexError("힙이 비어 있습니다.")

    item = h.heap[1]
    last = h.heap[h.heap_size]
    h.heap_size -= 1
    parent = 1
    child = 2

    while child <= h.heap_size:
        if child < h.heap_size and h.heap[child].key < h.heap[child + 1].key:
            child += 1
        if last.key >= h.heap[child].key:
            break

        h.heap[parent] = h.heap[child]
        parent = child
        child *= 2

    h.heap[parent] = last
    return item
