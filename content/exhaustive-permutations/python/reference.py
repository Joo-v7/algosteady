MAX_N = 7


def print_sequence(selected: list[int], length: int) -> None:
    print("{" + " ".join(str(value) for value in selected[:length]) + "}")


def generate_permutations(n: int, r: int, depth: int, selected: list[int], used: list[int]) -> None:
    if depth == r:
        print_sequence(selected, r)
        return

    for value in range(1, n + 1):
        if used[value]:
            continue

        selected[depth] = value
        used[value] = 1
        generate_permutations(n, r, depth + 1, selected, used)
        used[value] = 0
