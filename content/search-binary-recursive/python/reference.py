MAX_SIZE = 100
values = [0] * MAX_SIZE


def search_binary(key: int, low: int, high: int) -> int:
    if low > high:
        return -1

    middle = (low + high) // 2
    if key == values[middle]:
        return middle
    if key < values[middle]:
        return search_binary(key, low, middle - 1)
    return search_binary(key, middle + 1, high)
