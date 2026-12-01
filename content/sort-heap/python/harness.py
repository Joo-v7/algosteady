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
            submission["heap_sort"](values, n)
            if values[left:right + 1] != sorted(before[left:right + 1]):
                raise ValueError("정렬 순서 또는 원소 보존 오류")
        elif command == "SIFT":
            root, count = [int(next(tokens)) for _ in range(2)]
            if not 0 <= root < count <= n:
                sys.exit(2)
            submission["sift_down"](values, root, count)
            inside = set()
            for index in range(count):
                ancestor = index
                while ancestor > root:
                    ancestor = (ancestor - 1) // 2
                if ancestor != root:
                    continue
                inside.add(index)
                for child in [2 * index + 1, 2 * index + 2]:
                    if child < count and values[index] < values[child]:
                        raise ValueError("내려보내기 힙 순서 오류")
            if sorted(values) != sorted(before) or any(values[index] != before[index] for index in range(n) if index not in inside):
                raise ValueError("내려보내기 범위 또는 원소 보존 오류")
            left, right = root, count - 1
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
