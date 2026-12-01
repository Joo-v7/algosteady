import runpy
import sys

submission = runpy.run_path("/input/submission.py", run_name="submission")

tokens = iter(sys.stdin.read().split())
values = [1431655765] * 100
n = 0
while True:
    command = next(tokens, None)
    if command is None:
        break
    if command == "LOAD":
        n = int(next(tokens))
        if not 0 <= n <= 100:
            sys.exit(2)
        values[:] = [int(next(tokens)) for _ in range(n)] + [1431655765] * (100 - n)
    elif command in ("MAX",):
        before = list(values)
        k = int(next(tokens))
        if not 1 <= k <= n:
            sys.exit(2)
        result = submission["max_window_sum"](values, n, k)
        if type(result) is not int:
            raise ValueError("최대 합 반환 오류")
        print("MAX", result)
        if values != before:
            raise ValueError("입력 리스트·범위 보존 오류")
    else:
        sys.exit(2)
