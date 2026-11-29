import runpy
import sys

submission = runpy.run_path("/input/submission.py", run_name="submission")

tokens = iter(sys.stdin.read().split())
items = None
while True:
    command = next(tokens, None)
    if command is None:
        break
    if command == "SOLVE":
        n = int(next(tokens))
        capacity = int(next(tokens))
        if not 0 <= n <= 20:
            sys.exit(2)
        items = [submission["Item"](int(next(tokens)), int(next(tokens))) for _ in range(n)]
        table = [[-987654321] * 101 for _ in range(21)]
    elif command == "AGAIN" and items is not None:
        capacity = int(next(tokens))
    else:
        sys.exit(2)
    if not 0 <= capacity <= 100:
        sys.exit(2)
    before_items = [(item.weight, item.value) for item in items]
    before = [row[:] for row in table]
    result = submission["knapsack_01"](items, n, capacity, table)
    if [(item.weight, item.value) for item in items] != before_items:
        raise ValueError("입력 물건 보존 오류")
    if len(table) != 21 or any(len(row) != 101 for row in table):
        raise ValueError("표 크기 보존 오류")
    for i in range(21):
        for weight in range(101):
            if (i > n or weight > capacity) and table[i][weight] != before[i][weight]:
                raise ValueError("표 계산 범위 보존 오류")
    if type(result) is not int or result != table[n][capacity]:
        raise ValueError("표·반환값 불일치")
    print("VALUE", result)
    print("TABLE")
    for row in table[:n + 1]:
        print(*row[:capacity + 1])
