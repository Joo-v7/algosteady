MAX_SIZE = 100


def max_window_sum(values: list[int], n: int, k: int) -> int:
    # 첫 K개 원소의 합으로 현재 합·최대 합 초기화
    total = 0
    for index in range(k):
        total += values[index]
    best = total
    # 빠지는 원소를 빼고 들어오는 원소를 더해 구간 이동
    for index in range(k, n):
        total = total - values[index - k] + values[index]
        if total > best:
            best = total
    return best
