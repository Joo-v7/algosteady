MAX_N = 10


def print_sequence(selected: list[int], length: int) -> None:
    print("{" + " ".join(str(value) for value in selected[:length]) + "}")


def generate_subsets(n: int, index: int, selected: list[int]) -> None:
    if index > n:
        values = []
        for value in range(1, n + 1):
            if selected[value]:
                values.append(value)
        print_sequence(values, len(values))
        return
    # 현재 원소 제외 → 포함 → 선택 상태 복구
    selected[index] = 0
    generate_subsets(n, index + 1, selected)
    selected[index] = 1
    generate_subsets(n, index + 1, selected)
    selected[index] = 0
