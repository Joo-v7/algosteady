def partition(values: list[int], left: int, right: int) -> int:
    pivot = values[left]
    low = left + 1
    high = right

    while True:
        while low <= right and values[low] < pivot:
            low += 1
        while high > left and values[high] > pivot:
            high -= 1
        if low >= high:
            break

        values[low], values[high] = values[high], values[low]
        low += 1
        high -= 1

    values[left], values[high] = values[high], values[left]
    return high


def quick_sort(values: list[int], left: int, right: int) -> None:
    if left < right:
        pivot_index = partition(values, left, right)
        quick_sort(values, left, pivot_index - 1)
        quick_sort(values, pivot_index + 1, right)
