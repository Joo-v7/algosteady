MAX_SIZE = 100
values = [0] * MAX_SIZE


def search_binary(key: int, low: int, high: int) -> int:
    while low <= high:
        middle = (low + high) // 2
        if key == values[middle]:
            return middle
        if key > values[middle]:
            low = middle + 1
        else:
            high = middle - 1

    return -1
