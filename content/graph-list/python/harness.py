import runpy
import sys

submission = runpy.run_path("/input/submission.py", run_name="submission")

graphs = [submission["GraphType"](), submission["GraphType"]()]
for graph in graphs:
    graph.n = -1
    graph.adj_list = [object() for _ in range(50)]
    submission["init_graph"](graph)
current = 0


# 원형·중복·역방향 연결과 두 그래프의 노드 공유 검사
def validate_all():
    seen = set()
    all_neighbors = []
    for g in graphs:
        if not 0 <= g.n <= 50 or len(g.adj_list) != 50:
            raise ValueError("정점 수 또는 인접 리스트 크기 오류")
        neighbors = []
        for vertex, head in enumerate(g.adj_list):
            values = []
            node = head
            while node is not None:
                if not isinstance(node, submission["GraphNode"]) or id(node) in seen:
                    raise ValueError("순환 또는 공유된 간선 노드")
                seen.add(id(node))
                if vertex >= g.n or not 0 <= node.vertex < g.n or node.vertex == vertex or node.vertex in values:
                    raise ValueError("정점·중복 간선 오류")
                values.append(node.vertex)
                node = node.link
            neighbors.append(values)
        for vertex in range(g.n):
            if any(vertex not in neighbors[target] for target in neighbors[vertex]):
                raise ValueError("역방향 간선 누락")
        all_neighbors.append(neighbors)
    return all_neighbors


for line in sys.stdin:
    tokens = line.split()
    if not tokens:
        continue
    command = tokens[0]
    counts = {"USE": 1, "INIT": 1, "VERTEX": 0, "EDGE": 2, "SHOW": 0, "FREE": 0}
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
            submission["free_graph"](g)
            submission["init_graph"](g)
            if g.n != 0:
                raise ValueError("정점 수 초기화 오류")
            validate_all()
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
        case "FREE":
            submission["free_graph"](g)
            if g.n != 0:
                raise ValueError("그래프 연결 초기화 오류")
        case "SHOW":
            neighbors = validate_all()[current]
            print("LIST", g.n)
            for vertex in range(g.n):
                print(f"{vertex}:" + "".join(f" {target}" for target in neighbors[vertex]))
    validate_all()
for graph in graphs:
    submission["free_graph"](graph)
    if graph.n != 0:
        raise ValueError("그래프 연결 초기화 오류")
validate_all()
