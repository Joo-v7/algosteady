import runpy
import sys

submission = runpy.run_path("/input/submission.py", run_name="submission")

namespace = submission["set_init"].__globals__
expected = []
argument_counts = {"INIT": 1, "FIND": 1, "UNION": 2, "SAME": 2, "STATE": 0, "GROUPS": 0}


# 재귀 구현과 독립적인 반복형 경로 수집·압축 기대값
def expected_find(index):
    path = []
    while expected[index] != -1:
        path.append(index)
        index = expected[index]
    for node in path:
        expected[node] = index
    return index


for line in sys.stdin:
    tokens = line.split()
    if not tokens:
        continue
    command = tokens[0]
    if command not in argument_counts or len(tokens) != argument_counts[command] + 1:
        sys.exit(2)
    try:
        args = [int(value) for value in tokens[1:]]
    except ValueError:
        sys.exit(2)
    if command == "INIT":
        n = args[0]
        if not 0 <= n <= 100:
            sys.exit(2)
        submission["set_init"](n)
        expected = [-1] * n
    else:
        if any(index < 0 or index >= len(expected) for index in args):
            sys.exit(2)
        match command:
            case "FIND":
                root = expected_find(args[0])
                actual = submission["set_find"](args[0])
                if actual != root:
                    raise ValueError("대표 원소 반환 오류")
                print("FIND", actual)
            case "UNION":
                first = expected_find(args[0])
                second = expected_find(args[1])
                submission["set_union"](*args)
                if first != second:
                    expected[first] = second
            case "SAME":
                first = expected_find(args[0])
                second = expected_find(args[1])
                actual_first = submission["set_find"](args[0])
                actual_second = submission["set_find"](args[1])
                if (actual_first, actual_second) != (first, second):
                    raise ValueError("대표 원소 반환 오류")
                print("SAME", int(actual_first == actual_second))
            case "STATE":
                print("PARENT", *namespace["parent"][:len(expected)])
            case "GROUPS":
                print("GROUPS", namespace["parent"][:len(expected)].count(-1))
    if len(namespace["parent"]) < len(expected) or namespace["parent"][:len(expected)] != expected:
        raise ValueError("부모 연결·전체 경로 압축·다른 경로 보존 오류")

