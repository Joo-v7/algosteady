import runpy
import sys

submission = runpy.run_path("/input/submission.py", run_name="submission")

def expected_fib(n):
    previous, current = 0, 1
    for _ in range(n):
        previous, current = current, previous + current
    return previous


def reset():
    memo[:] = [0, 1] + [-1] * 45
    table[:] = [-1] * 47


memo = []
table = []
reset()
tokens = iter(sys.stdin.read().split())
while True:
    command = next(tokens, None)
    if command is None:
        break
    if command == "RESET":
        reset()
        print("RESET")
        continue
    n = int(next(tokens))
    if not 0 <= n <= 46:
        sys.exit(2)
    if command == "SEED":
        memo[n] = expected_fib(n)
    elif command in ("CACHE", "VALUES"):
        values = memo if command == "CACHE" else table
        print(command, *values[:n + 1])
    elif command in ("MEMO", "TABLE"):
        before_memo = list(memo)
        before_table = list(table)
        if command == "MEMO":
            result = submission["fib_memo"](n, memo)
            if table != before_table or before_memo[n] != -1 and memo != before_memo:
                raise ValueError("캐시 적중·다른 표 보존 오류")
            for index in range(47):
                if (index > n or before_memo[index] != -1) and memo[index] != before_memo[index]:
                    raise ValueError("기존 캐시·범위 보존 오류")
                if memo[index] != -1 and memo[index] != expected_fib(index):
                    raise ValueError("캐시 값 오류")
        else:
            result = submission["fib_table"](n, table)
            if memo != before_memo or table[:n + 1] != [expected_fib(index) for index in range(n + 1)] or table[n + 1:] != before_table[n + 1:]:
                raise ValueError("기저값·표 계산·범위 보존 오류")
        if len(memo) != 47 or len(table) != 47 or type(result) is not int or result != expected_fib(n):
            raise ValueError("피보나치 반환·리스트 크기 오류")
        print(command, result)
    else:
        sys.exit(2)
