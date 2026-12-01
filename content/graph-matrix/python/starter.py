MAX_VERTICES = 50


class GraphType:
    def __init__(self):
        self.n = 0
        self.adj_mat = [[0] * MAX_VERTICES for _ in range(MAX_VERTICES)]


def init_graph(g: GraphType) -> None:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def insert_vertex(g: GraphType) -> None:
    # 함수 본문을 구현하세요.
    raise NotImplementedError


def insert_edge(g: GraphType, u: int, v: int) -> None:
    # 함수 본문을 구현하세요.
    raise NotImplementedError
