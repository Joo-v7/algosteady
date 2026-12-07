import runpy
import sys

submission = runpy.run_path("/input/submission.py", run_name="submission")
INF = 1000000000
g = submission["GraphType"]()
original = [[0 if row == column else INF for column in range(50)] for row in range(50)]


def initialize(n):
    if not 1 <= n <= 50:
        sys.exit(2)
    g.n = n
    for row in range(50):
        for column in range(50):
            original[row][column] = 0 if row == column else INF
    g.weight = [list(row) for row in original]


def add_edge(source, target, weight):
    if not 0 <= source < g.n or not 0 <= target < g.n or source == target or not -1000 <= weight <= 1000:
        sys.exit(2)
    original[source][target] = weight

    g.weight[source][target] = weight


def validate_original():
    if g.n != current_n:
        raise ValueError("정점 수 변경")
    if g.weight != original:
        raise ValueError("원본 가중치 행렬 변경")


current_n = 0
for line in sys.stdin:
    tokens = line.split()
    if not tokens:
        continue
    command = tokens[0]
    counts = {"INIT": 1, "EDGE": 3, "ALL": 0}
    if command not in counts or len(tokens) != counts[command] + 1:
        sys.exit(2)
    try:
        args = [int(value) for value in tokens[1:]]
    except ValueError:
        sys.exit(2)
    match command:
        case "INIT":
            initialize(args[0])
            current_n = args[0]
        case "EDGE":
            if current_n == 0:
                sys.exit(2)
            add_edge(*args)
        case "ALL":
            if current_n == 0:
                sys.exit(2)
            distance = [[-987654321] * 50 for _ in range(50)]
            status = submission["floyd_warshall"](g, distance)
            validate_original()
            if status not in (True, False) or len(distance) != 50 or any(len(row) != 50 for row in distance):
                raise ValueError("거리 행렬 크기 또는 반환값 오류")
            for source in range(50):
                for target in range(50):
                    if (source >= g.n or target >= g.n) and distance[source][target] != -987654321:
                        raise ValueError("거리 행렬 범위 밖 변경")
            if not status:
                print("NEGATIVE_CYCLE")
            else:
                print("DIST")
                for row in distance[:g.n]:
                    print(*["INF" if value == INF else value for value in row[:g.n]])
