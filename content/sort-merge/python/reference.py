MAX_SIZE = 100
buffer = [0] * MAX_SIZE


def merge(values: list[int], left: int, mid: int, right: int) -> None:
    first = left
    second = mid + 1
    target = left

    while first <= mid and second <= right:
        if values[first] <= values[second]:
            buffer[target] = values[first]
            first += 1
        else:
            buffer[target] = values[second]
            second += 1
        target += 1

    while first <= mid:
        buffer[target] = values[first]
        first += 1
        target += 1
    while second <= right:
        buffer[target] = values[second]
        second += 1
        target += 1

    for index in range(left, right + 1):
        values[index] = buffer[index]


def merge_sort(values: list[int], left: int, right: int) -> None:
    if left < right:
        mid = left + (right - left) // 2
        merge_sort(values, left, mid)
        merge_sort(values, mid + 1, right)
        merge(values, left, mid, right)
