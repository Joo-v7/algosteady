import runpy
import sys

submission = runpy.run_path("/input/submission.py", run_name="submission")

namespace = submission["search_binary"].__globals__
n = 0
tokens = iter(sys.stdin.read().split())
while True:
    command = next(tokens, None)
    if command is None:
        break
    try:
        if command == "LOAD":
            n = int(next(tokens))
            if not 0 <= n <= 100:
                sys.exit(2)
            numbers = [int(next(tokens)) for _ in range(n)]
            if numbers != sorted(numbers) or any(not -1000000 <= value <= 1000000 for value in numbers):
                sys.exit(2)
            namespace["values"][:] = numbers + [1431655765] * (100 - n)
            continue
        if command not in ("SEARCH", "CHECK"):
            sys.exit(2)
        key, low, high = [int(next(tokens)) for _ in range(3)]
        if not 0 <= low <= n or not -1 <= high < n:
            sys.exit(2)
    except (ValueError, StopIteration):
        sys.exit(2)
    before = list(namespace["values"])
    expected = any(before[index] == key for index in range(low, high + 1))
    result = submission["search_binary"](key, low, high)
    if namespace["values"] != before:
        raise ValueError("탐색 중 원본 리스트 변경")
    if expected:
        if not isinstance(result, int) or not low <= result <= high or before[result] != key:
            raise ValueError("탐색 결과·지정 범위 오류")
    elif result != -1:
        raise ValueError("없는 키 또는 빈 탐색 구간 오류")
    if command == "SEARCH":
        print("SEARCH", result)
    elif result == -1:
        print("ABSENT")
    else:
        print("FOUND", key)
