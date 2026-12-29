MAX_N = 46


def fib_memo(n: int, memo: list[int]) -> int:
    if memo[n] != -1:
        return memo[n]

    previous = fib_memo(n - 1, memo)
    before_previous = fib_memo(n - 2, memo)
    memo[n] = previous + before_previous
    return memo[n]


def fib_table(n: int, table: list[int]) -> int:
    table[0] = 0
    if n >= 1:
        table[1] = 1

    for index in range(2, n + 1):
        table[index] = table[index - 1] + table[index - 2]

    return table[n]
