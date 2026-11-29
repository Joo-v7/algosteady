import runpy
import sys

submission = runpy.run_path("/input/submission.py", run_name="submission")

# 입력과 원소 보존 검사는 학습 구현과 독립적으로 수행
tokens = iter(sys.stdin.read().split())
values = None
while True:
    command = next(tokens, None)
    if command is None:
        break
    try:
        if command == "LOAD":
            n = int(next(tokens))
            if not 0 <= n <= 100:
                sys.exit(2)
            values = [int(next(tokens)) for _ in range(n)]
            if any(value < -1000000 or value > 1000000 for value in values):
                sys.exit(2)
            continue
        if values is None:
            sys.exit(2)
        before = list(values)
        n = len(values)
        left, right = 0, n - 1
        if command == "SORT":
            left, right = [int(next(tokens)) for _ in range(2)]
            if not 0 <= left <= n or not -1 <= right < n:
                sys.exit(2)
            submission["quick_sort"](values, left, right)
            if values[left:right + 1] != sorted(before[left:right + 1]):
                raise ValueError("정렬 순서 또는 원소 보존 오류")
        elif command == "PARTITION":
            left, right = [int(next(tokens)) for _ in range(2)]
            if not 0 <= left <= right < n:
                sys.exit(2)
            pivot = before[left]
            index = submission["partition"](values, left, right)
            if not isinstance(index, int) or not left <= index <= right or values[index] != pivot:
                raise ValueError("피벗 반환 위치 오류")
            if any(value > pivot for value in values[left:index]) or any(value < pivot for value in values[index + 1:right + 1]):
                raise ValueError("피벗 분할 순서 오류")
            if sorted(values[left:right + 1]) != sorted(before[left:right + 1]):
                raise ValueError("분할 중 원소 손실")
        else:
            sys.exit(2)
    except (ValueError, StopIteration) as error:
        print(str(error) or "테스트 호출 오류", file=sys.stderr)
        sys.exit(2)
    if len(values) != n or values[:left] != before[:left] or values[right + 1:] != before[right + 1:]:
        raise ValueError("정렬 범위 또는 리스트 길이 변경")
    if command == "SORT":
        print("SORT", *values)
    else:
        print(command, "OK")
