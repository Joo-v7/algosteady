MAX_VERTICES = 50
INF = 1000000000


class Edge:
    def __init__(self, start: int, end: int, weight: int):
        self.start = start
        self.end = end
        self.weight = weight


class GraphType:
    def __init__(self):
        self.n = 0
        self.edge_count = 0
        self.edges = []


# 크루스칼의 보조 집합 찾기 제공
def set_find(parent: list[int], vertex: int) -> int:
    if parent[vertex] == -1:
        return vertex
    parent[vertex] = set_find(parent, parent[vertex])
    return parent[vertex]


def kruskal(g: GraphType, mst: list[Edge | None]) -> int:
    parent = [-1] * g.n
    g.edges.sort(key=lambda edge: edge.weight)
    count = 0
    for edge in g.edges:
        if count == g.n - 1:
            break
        start_root = set_find(parent, edge.start)
        end_root = set_find(parent, edge.end)
        if start_root == end_root:
            continue
        mst[count] = edge
        count += 1
        parent[start_root] = end_root
    if count != g.n - 1:
        return -1
    return count
