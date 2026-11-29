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


def bellman_ford(g: GraphType, start: int, distance: list[int]) -> bool:
    # 함수 본문을 구현하세요.
    raise NotImplementedError
