import runpy
import sys

submission = runpy.run_path("/input/submission.py", run_name="submission")

graphs = [submission["GraphType"](), submission["GraphType"]()]
for graph in graphs:
    graph.n = -1
    graph.adj_mat = [[555] * 50 for _ in range(50)]
    submission["init_graph"](graph)
current = 0


def validate(g):
    if not 0 <= g.n <= 50 or len(g.adj_mat) != 50 or any(len(row) != 50 for row in g.adj_mat):
        raise ValueError("정점 수 또는 행렬 크기 오류")
    for row in range(50):
        for column in range(50):
            value = g.adj_mat[row][column]
            if value not in (0, 1) or value != g.adj_mat[column][row]:
                raise ValueError("무방향 간선 연결 오류")
            if (row >= g.n or column >= g.n or row == column) and value != 0:
                raise ValueError("초기화 또는 간선 범위 오류")


for line in sys.stdin:
    tokens = line.split()
    if not tokens:
        continue
    command = tokens[0]
    counts = {"USE": 1, "INIT": 1, "VERTEX": 0, "EDGE": 2, "SHOW": 0}
    if command not in counts or len(tokens) != counts[command] + 1:
        sys.exit(2)
    try:
        args = [int(value) for value in tokens[1:]]
    except ValueError:
        sys.exit(2)
    g = graphs[current]
    match command:
        case "USE":
            if args[0] not in (0, 1):
                sys.exit(2)
            current = args[0]
        case "INIT":
            if not 0 <= args[0] <= 50:
                sys.exit(2)
            submission["init_graph"](g)
            if g.n != 0:
                raise ValueError("정점 수 초기화 오류")
            validate(g)
            for count in range(args[0]):
                submission["insert_vertex"](g)
                if g.n != count + 1:
                    raise ValueError("정점 추가 오류")
        case "VERTEX":
            before = g.n
            submission["insert_vertex"](g)
            if g.n != before + 1:
                raise ValueError("정점 추가 오류")
        case "EDGE":
            submission["insert_edge"](g, *args)
        case "SHOW":
            print("MATRIX", g.n)
            for row in g.adj_mat[:g.n]:
                print(*[int(value) for value in row[:g.n]])
    for graph in graphs:
        validate(graph)
