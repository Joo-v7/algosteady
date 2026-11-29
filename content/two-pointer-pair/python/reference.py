MAX_SIZE = 100


def two_sum(values: list[int], n: int, target: int) -> tuple[int, int]:
    left = 0
    right = n - 1
    # 양 끝의 합에 따라 한쪽 포인터 이동
    while left < right:
        total = values[left] + values[right]
        if total == target:
            return left, right
        if total < target:
            left += 1
        else:
            right -= 1
    return -1, -1
