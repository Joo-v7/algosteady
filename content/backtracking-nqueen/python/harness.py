import runpy
import sys

submission = runpy.run_path("/input/submission.py", run_name="submission")

tokens = iter(sys.stdin.read().split())
while True:
    command = next(tokens, None)
    if command is None:
        break
    n = int(next(tokens))
    if not 1 <= n <= 10:
        sys.exit(2)
    row = 0
    column = 0
    if command == "CONTINUE":
        row = int(next(tokens))
    elif command == "SAFE":
        row = int(next(tokens))
        column = int(next(tokens))
    elif command != "SOLVE":
        sys.exit(2)
    if not 0 <= row <= n or command == "SAFE" and not (row < n and 0 <= column < n):
        sys.exit(2)
    columns = [-1] * 10
    for index in range(row):
        columns[index] = int(next(tokens))
    before = list(columns)
    if command == "SAFE":
        result = submission["is_safe"](columns, row, column)
        if result not in (False, True):
            raise ValueError("안전 여부 반환 오류")
        print("SAFE", int(result))
    else:
        result = submission["solve_n_queens"](n, row, columns)
        if type(result) is not int:
            raise ValueError("해의 개수 반환 오류")
        print("COUNT", result)
    if columns != before:
        raise ValueError("부분 배치·선택 상태 복구 오류")
