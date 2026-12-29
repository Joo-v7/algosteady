MAX_N = 10


def print_sequence(selected: list[int], length: int) -> None:
    print("{" + " ".join(str(value) for value in selected[:length]) + "}")


def generate_combinations(n: int, r: int, start: int, depth: int, selected: list[int]) -> None:
    if depth == r:
        print_sequence(selected, r)
        return

    for value in range(start, n + 1):
        selected[depth] = value
        generate_combinations(n, r, value + 1, depth + 1, selected)
