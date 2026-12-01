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
    if not 0 <= source < g.n or not 0 <= target < g.n or source == target or not -1000000 <= weight <= 1000000:
        sys.exit(2)
    original[source][target] = weight
    original[target][source] = weight
    for edge in g.edges:
        if (edge.start == source and edge.end == target) or (edge.start == target and edge.end == source):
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
        key = tuple(sorted((edge.start, edge.end)))
        if key in actual:
            raise ValueError("중복 간선 생성")
        actual[key] = edge.weight
    expected = {}
    for source in range(g.n):
        for target in range(source):
            if source != target and original[source][target] != INF:
                expected[(target, source)] = original[source][target]
    if g.edge_count != len(g.edges) or actual != expected:
        raise ValueError("원본 간선·가중치 변경")


def expected_cost():
    selected = {0}
    cost = 0
    while len(selected) < g.n:
        choices = [(original[source][target], target) for source in selected for target in range(g.n)
                   if target not in selected and original[source][target] != INF]
        if not choices:
            return None
        weight, target = min(choices)
        cost += weight
        selected.add(target)
    return cost


def validate_mst(mst, count):
    if len(mst) != g.n - 1:
        raise ValueError("결과 리스트 길이 변경")
    expected = expected_cost()
    if count == -1:
        if expected is not None:
            raise ValueError("연결된 그래프를 실패로 판정")
        print("DISCONNECTED")
        return
    if count != g.n - 1 or expected is None:
        raise ValueError("신장 트리 간선 수 또는 연결성 오류")
    parent = list(range(g.n))
    total = 0
    for edge in mst[:count]:
        if not isinstance(edge, submission["Edge"]) or not 0 <= edge.start < g.n or not 0 <= edge.end < g.n:
            raise ValueError("신장 트리 간선 오류")
        if edge.start == edge.end or original[edge.start][edge.end] == INF or edge.weight != original[edge.start][edge.end]:
            raise ValueError("존재하지 않는 간선 또는 비용")
        first, second = edge.start, edge.end
        while parent[first] != first:
            first = parent[first]
        while parent[second] != second:
            second = parent[second]
        if first == second:
            raise ValueError("신장 트리 사이클")
        parent[first] = second
        total += edge.weight
    if total != expected:
        raise ValueError("최소 비용이 아닌 신장 트리")
    print("MST", count, total)


current_n = 0
for line in sys.stdin:
    tokens = line.split()
    if not tokens:
        continue
    command = tokens[0]
    counts = {"INIT": 1, "EDGE": 3, "MST": 0}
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
        case "MST":
            if current_n == 0:
                sys.exit(2)
            mst = [None] * (g.n - 1)
            count = submission["kruskal"](g, mst)
            validate_original()
            validate_mst(mst, count)
