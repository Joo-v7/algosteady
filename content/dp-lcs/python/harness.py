import runpy
import sys

submission = runpy.run_path("/input/submission.py", run_name="submission")

lines = iter(sys.stdin.read().splitlines())
table = [[-987654321] * 101 for _ in range(101)]
for command in lines:
    if command != "SOLVE":
        sys.exit(2)
    a = next(lines)
    b = next(lines)
    m, n = len(a), len(b)
    if m > 100 or n > 100:
        sys.exit(2)
    before = [row[:] for row in table]
    result = submission["lcs_length"](a, b, table)
    if len(table) != 101 or any(len(row) != 101 for row in table):
        raise ValueError("표 크기 보존 오류")
    for i in range(101):
        for j in range(101):
            if (i > m or j > n) and table[i][j] != before[i][j]:
                raise ValueError("표 계산 범위 보존 오류")
    if type(result) is not int or result != table[m][n]:
        raise ValueError("표·반환값 불일치")
    print("LENGTH", result)
    print("TABLE")
    for row in table[:m + 1]:
        print(*row[:n + 1])
