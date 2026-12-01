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
    elif command in ("PAIR", "CHECK"):
        before = list(values)
        target = int(next(tokens))
        exists = any(values[left] + values[right] == target for left in range(n) for right in range(left + 1, n))
        result = submission["two_sum"](values, n, target)
        if not isinstance(result, tuple) or len(result) != 2 or any(type(index) is not int for index in result):
            raise ValueError("인덱스 튜플 반환 오류")
        left, right = result
        if exists:
            if not 0 <= left < right < n or values[left] + values[right] != target:
                raise ValueError("같은 인덱스·목표 합 오류")
        elif result != (-1, -1):
            raise ValueError("없는 쌍 반환 오류")
        if command == "PAIR":
            print("PAIR", left, right)
        else:
            print("FOUND" if exists else "ABSENT")
        if values != before:
            raise ValueError("입력 리스트·범위 보존 오류")
    else:
        sys.exit(2)
