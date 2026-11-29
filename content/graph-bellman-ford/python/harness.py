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
    g.edges = []
    g.edge_count = 0


def add_edge(source, target, weight):
    if not 0 <= source < g.n or not 0 <= target < g.n or source == target or not -1000 <= weight <= 1000:
        sys.exit(2)
    original[source][target] = weight

    for edge in g.edges:
        if (edge.start == source and edge.end == target):
            edge.weight = weight
            break
    else:
        g.edges.append(submission["Edge"](source, target, weight))
        g.edge_count += 1


def validate_original():
    if g.n != current_n:
        raise ValueError("정점 수 변경")
    actual = {}
    for edge in g.edges:
        if not 0 <= edge.start < g.n or not 0 <= edge.end < g.n or edge.start == edge.end:
            raise ValueError("간선 정점 범위 오류")
        key = (edge.start, edge.end)
        if key in actual:
            raise ValueError("중복 간선 생성")
        actual[key] = edge.weight
    expected = {}
    for source in range(g.n):
        for target in range(g.n):
            if source != target and original[source][target] != INF:
                expected[(source, target)] = original[source][target]
    if g.edge_count != len(g.edges) or actual != expected:
        raise ValueError("원본 간선·가중치 변경")


current_n = 0
for line in sys.stdin:
    tokens = line.split()
    if not tokens:
        continue
    command = tokens[0]
    counts = {"INIT": 1, "EDGE": 3, "PATH": 1}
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
        case "PATH":
            if current_n == 0 or not 0 <= args[0] < g.n:
                sys.exit(2)
            distance = [-987654321] * g.n
            status = submission["bellman_ford"](g, args[0], distance)
            if status not in (True, False):
                raise ValueError("음수 사이클 반환값 오류")
            validate_original()
            if len(distance) != g.n:
                raise ValueError("거리 리스트 길이 변경")
            if not status:
                print("NEGATIVE_CYCLE")
            else:
                print("DIST", *["INF" if value == INF else value for value in distance])
