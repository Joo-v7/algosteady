MAX_LENGTH = 100


def lcs_length(a: str, b: str, table: list[list[int]]) -> int:
    m = len(a)
    n = len(b)

    for i in range(m + 1):
        table[i][0] = 0
    for j in range(n + 1):
        table[0][j] = 0

    for i in range(1, m + 1):
        for j in range(1, n + 1):
            if a[i - 1] == b[j - 1]:
                table[i][j] = table[i - 1][j - 1] + 1
            else:
                table[i][j] = max(table[i - 1][j], table[i][j - 1])

    return table[m][n]
