MAX_SIZE = 100


def max_window_sum(values: list[int], n: int, k: int) -> int:
    total = 0
    for index in range(k):
        total += values[index]
    best = total

    for index in range(k, n):
        total = total - values[index - k] + values[index]
        if total > best:
            best = total

    return best
