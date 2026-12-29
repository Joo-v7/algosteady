MAX_N = 10


def is_safe(columns: list[int], row: int, column: int) -> bool:
    for previous in range(row):
        if columns[previous] == column or abs(columns[previous] - column) == row - previous:
            return False
    return True


def solve_n_queens(n: int, row: int, columns: list[int]) -> int:
    if row == n:
        return 1

    count = 0
    for column in range(n):
        if not is_safe(columns, row, column):
            continue

        columns[row] = column
        count += solve_n_queens(n, row + 1, columns)
        columns[row] = -1

    return count
