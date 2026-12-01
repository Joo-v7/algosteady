import runpy
import sys

submission = runpy.run_path("/input/submission.py", run_name="submission")
INF = 1000000000
g = submission["GraphType"]()
original = [[0 if row == column else INF for column in range(50)] for row in range(50)]

g = submission["GraphType"]()
for line in sys.stdin:
    tokens = line.split()
    if not tokens:
        continue
    command = tokens[0]
    counts = {"INIT": 1, "EDGE": 2, "SORT": 0}
    if command not in counts or len(tokens) != counts[command] + 1:
        sys.exit(2)
    try:
        args = [int(value) for value in tokens[1:]]
    except ValueError:
        sys.exit(2)
    match command:
        case "INIT":
            if not 1 <= args[0] <= 50:
                sys.exit(2)
            g.n = args[0]
            g.adj_mat = [[0] * 50 for _ in range(50)]
        case "EDGE":
            source, target = args
            if not 0 <= source < g.n or not 0 <= target < g.n or source == target:
                sys.exit(2)
            g.adj_mat[source][target] = 1
        case "SORT":
            if g.n == 0:
                sys.exit(2)
            original_n = g.n
            original = [list(row) for row in g.adj_mat]
            order = [-987654321] * g.n
            count = submission["topological_sort"](g, order)
            if g.n != original_n or g.adj_mat != original or len(order) != g.n:
                raise ValueError("원본 그래프 또는 결과 리스트 변경")
            if count == -1:
                print("CYCLE")
                continue
            if count != g.n or sorted(order) != list(range(g.n)):
                raise ValueError("위상 순서 중복·누락 오류")
            positions = {vertex: index for index, vertex in enumerate(order)}
            for source in range(g.n):
                for target in range(g.n):
                    if g.adj_mat[source][target] and positions[source] >= positions[target]:
                        raise ValueError("위상 선후 관계 오류")
            print("ORDER_VALID", count)
