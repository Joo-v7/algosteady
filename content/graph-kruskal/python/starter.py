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
    # 함수 본문을 구현하세요.
    raise NotImplementedError
