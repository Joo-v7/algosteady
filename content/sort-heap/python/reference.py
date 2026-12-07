def sift_down(values: list[int], root: int, n: int) -> None:
    item = values[root]
    child = root * 2 + 1
    while child < n:
        if child + 1 < n and values[child] < values[child + 1]:
            child += 1
        if item >= values[child]:
            break
        values[root] = values[child]
        root = child
        child = root * 2 + 1
    values[root] = item


def heap_sort(values: list[int], n: int) -> None:
    # 마지막 부모부터 최대 힙 구성
    for root in range(n // 2 - 1, -1, -1):
        sift_down(values, root, n)
    # 최댓값을 뒤로 이동하고 남은 힙 복원
    for end in range(n - 1, 0, -1):
        values[0], values[end] = values[end], values[0]
        sift_down(values, 0, end)
